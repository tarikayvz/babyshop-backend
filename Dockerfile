FROM eclipse-temurin:21-jdk-jammy AS build

WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw -B dependency:go-offline

COPY src/ src/

RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

RUN groupadd --system babyshop && \
    useradd --system --gid babyshop babyshop && \
    mkdir -p /app/uploads && \
    chown -R babyshop:babyshop /app

COPY --from=build --chown=babyshop:babyshop \
    /app/target/babyshop-0.0.1-SNAPSHOT.jar /app/app.jar

USER babyshop

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
