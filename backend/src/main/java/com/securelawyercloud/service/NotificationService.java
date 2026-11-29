package com.securelawyercloud.service;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.NotificationRepository;
import com.securelawyercloud.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import java.time.Instant;import java.util.*;

@Service
public class NotificationService {
 private final NotificationRepository notifications;
 public NotificationService(NotificationRepository notifications){this.notifications=notifications;}
 // Participates in the domain transaction: rollback means no phantom notification.
 @Transactional(propagation=Propagation.MANDATORY)
 public void publish(String recipient,String caseId,String meetingId,String eventKey,String type,String message){
  if(!notifications.existsByRecipientIdAndEventKey(recipient,eventKey))notifications.saveAndFlush(new Notification(recipient,caseId,meetingId,eventKey,type,message));
 }
 public record Item(String id,String caseId,String meetingId,String type,String message,Instant createdAt,Instant readAt){}
 public record Inbox(List<Item> items,long total,int totalPages,long unreadCount){}
 private Item item(Notification n){return new Item(n.getId(),n.getCaseId(),n.getMeetingId(),n.getType(),n.getMessage(),n.getCreatedAt(),n.getReadAt());}
 @Transactional(readOnly=true)
 public Inbox list(String user,boolean unread,int page){var result=notifications.inbox(user,unread,PageRequest.of(page,10,Sort.by(Sort.Order.desc("createdAt"),Sort.Order.desc("id"))));return new Inbox(result.stream().map(this::item).toList(),result.getTotalElements(),result.getTotalPages(),count(user));}
 @Transactional(readOnly=true) public long count(String user){return notifications.countByRecipientIdAndReadAtIsNull(user);}
 @Transactional public Item read(String user,String id){var n=notifications.findByIdAndRecipientId(id,user).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Notification not found."));n.markRead();notifications.flush();return item(n);}
 @Transactional public void readPage(String user,List<String> ids){for(String id:new TreeSet<>(ids))read(user,id);}
}
