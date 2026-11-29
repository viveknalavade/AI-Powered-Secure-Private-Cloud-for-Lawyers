package com.securelawyercloud.repository;
import com.securelawyercloud.entity.Notification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import java.util.*;

public interface NotificationRepository extends JpaRepository<Notification,String> {
 @Query("select n from Notification n where n.recipientId=:user and (:unread=false or n.readAt is null)")
 Page<Notification> inbox(String user,boolean unread,Pageable page);
 long countByRecipientIdAndReadAtIsNull(String user);
 boolean existsByRecipientIdAndEventKey(String user,String eventKey);
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 Optional<Notification> findByIdAndRecipientId(String id,String user);
}
