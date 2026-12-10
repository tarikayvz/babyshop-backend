package babyshop.service;
import babyshop.entity.*;
import babyshop.enums.*;
import babyshop.repository.*;
import babyshop.dto.support.SupportRequests.*;
import babyshop.dto.common.PageResponse;
import babyshop.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.*;
import java.time.Instant;
@Service @RequiredArgsConstructor @Transactional
public class SupportService {
 private final SupportTicketRepository tickets;
 private final SupportMessageRepository messages;
 private final SupportTicketHistoryRepository histories;
 private final UserRepository users;
 private final OrderRepository orders;
 private final SupportEventService events;
 private ApiException error(HttpStatus s,String c){return new ApiException(s,c,c);}
 private void role(Long id,boolean admin){var u=users.findById(id).orElseThrow(()->error(HttpStatus.FORBIDDEN,"ACCESS_DENIED")); if(!u.isActive() || !u.getRole().name().equals(admin?"ADMIN":"CUSTOMER")) throw error(HttpStatus.FORBIDDEN,"ACCESS_DENIED");}
 private SupportTicket access(Long user,Long id,boolean admin,boolean lock){role(user,admin); var t=(lock?tickets.findByIdForUpdate(id):tickets.findById(id)).orElseThrow(()->error(HttpStatus.NOT_FOUND,"TICKET_NOT_FOUND")); if(!admin&&!t.getUserId().equals(user)) throw error(HttpStatus.NOT_FOUND,"TICKET_NOT_FOUND");return t;}
 private Pageable page(int p,int s){if(p<0||s<1||s>100)throw error(HttpStatus.BAD_REQUEST,"INVALID_PAGE");return PageRequest.of(p,s);}
 private void history(SupportTicket t,Long user,SupportTicketStatus old,String reason){var h=new SupportTicketHistory();h.setTicketId(t.getId());h.setChangedBy(user);h.setPreviousStatus(old);h.setNewStatus(t.getStatus());h.setReason(reason);histories.saveAndFlush(h); events.status(t,h.getId());}
 private void transition(SupportTicket t,Long user,SupportTicketStatus next,String reason){var old=t.getStatus();if(old==next)return;t.setStatus(next);t.setUpdatedAt(Instant.now());tickets.save(t);history(t,user,old,reason);}
 private SupportMessage message(SupportTicket t,Long user,boolean admin,String body){var m=new SupportMessage();m.setTicketId(t.getId());m.setSenderId(user);m.setSenderType(admin?SupportMessageSender.ADMIN:SupportMessageSender.CUSTOMER);m.setMessage(body.trim());t.setUpdatedAt(Instant.now());tickets.save(t);messages.saveAndFlush(m); if(admin) events.reply(t,m.getId()); else if(t.getAssignedAdminId()!=null) events.adminReply(t,m.getId()); return m;}
 public SupportTicket create(Long user,Create r){role(user,false);if(r.orderId()!=null&&orders.findByIdAndUserId(r.orderId(),user).isEmpty())throw error(HttpStatus.NOT_FOUND,"ORDER_NOT_FOUND");var t=new SupportTicket();t.setUserId(user);t.setOrderId(r.orderId());t.setSubject(r.subject().trim());t.setCategory(r.category());tickets.saveAndFlush(t);history(t,user,null,"Created");message(t,user,false,r.message());return t;}
 @Transactional(readOnly=true) public PageResponse<SupportTicket> list(Long user,boolean admin,SupportTicketStatus status,int p,int s){role(user,admin);var pg=page(p,s);pg=PageRequest.of(p,s,Sort.by(Sort.Direction.DESC,"updatedAt","id"));return PageResponse.from(admin?(status==null?tickets.findAll(pg):tickets.findByStatus(status,pg)):(status==null?tickets.findByUserId(user,pg):tickets.findByUserIdAndStatus(user,status,pg)));}
 @Transactional(readOnly=true) public SupportTicket detail(Long u,Long id,boolean a){return access(u,id,a,false);}
 @Transactional(readOnly=true) public PageResponse<SupportMessage> messages(Long u,Long id,boolean a,int p,int s){access(u,id,a,false);return PageResponse.from(messages.findByTicketIdOrderByIdAsc(id,page(p,s)));}
 @Transactional(readOnly=true) public PageResponse<SupportTicketHistory> history(Long u,Long id,boolean a,int p,int s){access(u,id,a,false);return PageResponse.from(histories.findByTicketIdOrderByIdAsc(id,page(p,s)));}
 public SupportMessage reply(Long u,Long id,boolean a,Message r){var t=access(u,id,a,true);if(t.getStatus()==SupportTicketStatus.CLOSED)throw error(HttpStatus.CONFLICT,"TICKET_CLOSED");transition(t,u,a?SupportTicketStatus.WAITING_CUSTOMER:SupportTicketStatus.IN_PROGRESS,"New reply");return message(t,u,a,r.message());}
 public SupportTicket close(Long u,Long id){var t=access(u,id,false,true);transition(t,u,SupportTicketStatus.CLOSED,"Customer closed ticket");return t;}
 public SupportTicket status(Long u,Long id,Status r){var t=access(u,id,true,true);if(t.getStatus()==SupportTicketStatus.CLOSED&&r.status()!=SupportTicketStatus.CLOSED)throw error(HttpStatus.CONFLICT,"TICKET_CLOSED");transition(t,u,r.status(),r.reason());return t;}
 public SupportTicket priority(Long u,Long id,Priority r){var t=access(u,id,true,true);t.setPriority(r.priority());return tickets.save(t);}
 public SupportTicket assign(Long u,Long id,Assign r){var t=access(u,id,true,true);role(r.adminId(),true);t.setAssignedAdminId(r.adminId());return tickets.save(t);}
}