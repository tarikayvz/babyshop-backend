package babyshop.controller;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import babyshop.entity.User;
import babyshop.enums.UserRole;
import babyshop.repository.UserRepository;
import babyshop.dto.common.PageResponse;
import babyshop.exception.ApiException;

@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {
    private final EntityManager em;
    private final UserRepository users;
    public AdminCustomerController(EntityManager em, UserRepository users) { this.em=em; this.users=users; }
    public record Customer(Long id,String firstName,String lastName,String email,String phone,boolean active,boolean emailVerified,Instant createdAt) {}
    public record Detail(Customer customer,long orderCount,BigDecimal netSpent) {}
    public record OrderRow(Long id,String orderNumber,String status,String paymentStatus,BigDecimal totalPrice,Instant createdAt) {}
    public record ActiveRequest(@NotNull Boolean active) {}
    private Customer map(User u) { return new Customer(u.getId(),u.getFirstName(),u.getLastName(),u.getEmail(),u.getPhone(),u.isActive(),u.isEmailVerified(),u.getCreatedAt()); }
    private User check(User u) { if(u==null || u.getRole()!=UserRole.CUSTOMER) throw new ApiException(HttpStatus.NOT_FOUND,"CUSTOMER_NOT_FOUND","Müşteri bulunamadı."); return u; }
    private Pageable paging(int page,int size) { if(page<0 || size<1 || size>100 || (long)page*size>Integer.MAX_VALUE) throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_PAGE","Geçersiz sayfalama."); return PageRequest.of(page,size); }
    @GetMapping @Transactional(readOnly=true)
    public PageResponse<Customer> list(@RequestParam(defaultValue="") String search,@RequestParam(required=false) Boolean active,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        var p=paging(page,size);
        String where=" from User u where u.role = :role and (locate(lower(:q),lower(concat(concat(u.firstName,' '),u.lastName))) > 0 or locate(lower(:q),lower(u.email)) > 0)"+(active==null?"":" and u.active = :active");
        var rows=em.createQuery("select u"+where+" order by u.id desc",User.class).setParameter("role",UserRole.CUSTOMER).setParameter("q",search.trim());
        var count=em.createQuery("select count(u)"+where,Long.class).setParameter("role",UserRole.CUSTOMER).setParameter("q",search.trim());
        if(active!=null){rows.setParameter("active",active);count.setParameter("active",active);}
        return PageResponse.from(new PageImpl<>(rows.setFirstResult((int)p.getOffset()).setMaxResults(size).getResultList().stream().map(this::map).toList(),p,count.getSingleResult()));
    }
    @GetMapping("/{id}") @Transactional(readOnly=true)
    public Detail detail(@PathVariable Long id){
        User u=check(users.findById(id).orElse(null));
        long count=em.createQuery("select count(o) from Order o where o.user.id=:id",Long.class).setParameter("id",id).getSingleResult();
        BigDecimal spent=em.createQuery("select sum(p.amount-p.refundedAmount) from Payment p where p.order.user.id=:id and p.paidAt is not null",BigDecimal.class).setParameter("id",id).getSingleResult();
        return new Detail(map(u),count,spent==null?BigDecimal.ZERO:spent);
    }
    @GetMapping("/{id}/orders") @Transactional(readOnly=true)
    public PageResponse<OrderRow> orders(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
        check(users.findById(id).orElse(null)); var p=paging(page,size);
        var rows=em.createQuery("select o from Order o where o.user.id=:id order by o.id desc",babyshop.entity.Order.class).setParameter("id",id).setFirstResult((int)p.getOffset()).setMaxResults(size).getResultList().stream().map(o->new OrderRow(o.getId(),o.getOrderNumber(),o.getStatus().name(),o.getPaymentStatus().name(),o.getTotalPrice(),o.getCreatedAt())).toList();
        long count=em.createQuery("select count(o) from Order o where o.user.id=:id",Long.class).setParameter("id",id).getSingleResult();
        return PageResponse.from(new PageImpl<>(rows,p,count));
    }
    @PatchMapping("/{id}/active") @Transactional
    public Customer active(@PathVariable Long id,@Valid @RequestBody ActiveRequest request){
        User u=check(users.findByIdForUpdate(id).orElse(null));
        if(u.isActive()!=request.active()){u.setActive(request.active());u.incrementTokenVersion();}
        return map(u);
    }
}
