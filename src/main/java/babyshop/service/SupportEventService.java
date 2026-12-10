package babyshop.service;
import babyshop.entity.SupportTicket;
import babyshop.enums.NotificationType;
import babyshop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service @RequiredArgsConstructor @Transactional(propagation=Propagation.MANDATORY)
public class SupportEventService {
 private final NotificationCreationService notifications;
 private final MailOutboxService mail;
 private final UserRepository users;
 private void send(SupportTicket t,String key,String title,String body){
  notifications.create(t.getUserId(),NotificationType.SYSTEM,title,body,t.getId(),key);
  var user=users.findById(t.getUserId()).orElseThrow();
  mail.enqueue(user.getEmail(),"Babyshop - "+title,body,key);
 }
 public void status(SupportTicket t,Long historyId){send(t,"SUPPORT_HISTORY_"+historyId,"Destek talebi", "Talep #"+t.getId()+" durumu: "+t.getStatus().name());}
 public void reply(SupportTicket t,Long messageId){send(t,"SUPPORT_REPLY_"+messageId,"Yeni destek yaniti","Talep #"+t.getId()+" icin yeni yanit var. Hesabinizdan inceleyebilirsiniz.");}
 public void adminReply(SupportTicket t,Long messageId){notifications.create(t.getAssignedAdminId(),NotificationType.SYSTEM,"Yeni musteri yaniti","Talep #"+t.getId()+" icin yeni mesaj var.",t.getId(),"SUPPORT_CUSTOMER_REPLY_"+messageId);}
}
