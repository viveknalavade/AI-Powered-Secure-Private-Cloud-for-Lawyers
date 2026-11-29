package com.securelawyercloud.service;
import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.dto.LawyerProfileResponse;
import com.securelawyercloud.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import jakarta.persistence.*;
import java.time.Instant;import java.util.*;

@Service @Transactional(isolation=Isolation.READ_COMMITTED)
public class AdminWorkspaceService {
 private final JdbcTemplate db;private final UserRepository users;private final AdminActivityRepository activity;private final LawyerProfileService profiles;private final EntityManager em;
 public AdminWorkspaceService(JdbcTemplate db,UserRepository users,AdminActivityRepository activity,LawyerProfileService profiles,EntityManager em){this.db=db;this.users=users;this.activity=activity;this.profiles=profiles;this.em=em;}
 public record Account(String id,String fullName,String email,String phone,String role,boolean active,String profileId,Instant createdAt,long version){}
 public record Accounts(List<Account> items,long total,int totalPages){}
 public record Event(String id,String actorId,String targetId,String action,String reason,Instant createdAt){}
 public record Events(List<Event> items,long total,int totalPages){}
 public record Overview(Map<String,Object> totals,Map<String,Long> caseStatuses,List<Account> recentUsers){}
 private static ApiException denied(){return new ApiException(HttpStatus.FORBIDDEN,"An active administrator account is required.");}
 private void actor(String id){var u=users.findById(id).orElseThrow(AdminWorkspaceService::denied);if(u.getRole()!=Role.ADMIN||!u.isActive())throw denied();}
 private void guard(String actor){db.queryForObject("SELECT id FROM admin_control WHERE id=1 FOR UPDATE",Integer.class);actor(actor);}
 private static final String ACCOUNT_SELECT="SELECT u.id,u.full_name,u.email,u.phone,u.role,u.active,u.created_at,u.version,COALESCE(c.id,l.id,a.id) profile_id FROM users u LEFT JOIN clients c ON c.user_id=u.id LEFT JOIN lawyers l ON l.user_id=u.id LEFT JOIN admins a ON a.user_id=u.id ";
 private Account account(java.sql.ResultSet r)throws java.sql.SQLException{return new Account(r.getString("id"),r.getString("full_name"),r.getString("email"),r.getString("phone"),r.getString("role"),r.getBoolean("active"),r.getString("profile_id"),r.getTimestamp("created_at").toInstant(),r.getLong("version"));}
 public Accounts list(String actor,String query,Role role,Boolean active,int page){actor(actor);var args=new ArrayList<Object>();String where=" WHERE 1=1";if(query!=null&&!query.isBlank()){where+=" AND LOCATE(LOWER(?),LOWER(CONCAT(u.id,' ',u.full_name,' ',u.email)))>0";args.add(query.trim());}if(role!=null){where+=" AND u.role=?";args.add(role.name());}if(active!=null){where+=" AND u.active=?";args.add(active);}
  long total=db.queryForObject("SELECT COUNT(*) FROM users u"+where,Long.class,args.toArray());args.add(page*10);return new Accounts(db.query(ACCOUNT_SELECT+where+" ORDER BY u.created_at DESC,u.id DESC LIMIT 10 OFFSET ?",(r,n)->account(r),args.toArray()),total,(int)((total+9)/10));
 }
 public Overview overview(String actor){actor(actor);var totals=db.queryForMap("""
  SELECT (SELECT COUNT(*) FROM users) users,(SELECT COUNT(*) FROM clients) clients,
  (SELECT COUNT(*) FROM lawyers) lawyers,(SELECT COUNT(*) FROM users WHERE active=TRUE) activeUsers,
  (SELECT COUNT(*) FROM lawyers WHERE verification_status='PENDING_VERIFICATION') pendingVerification,
  (SELECT COUNT(*) FROM legal_cases) cases,(SELECT COUNT(*) FROM documents) documents,
  (SELECT COUNT(*) FROM meetings WHERE starts_at>UTC_TIMESTAMP() AND status<>'CANCELLED') upcomingMeetings
  """);var statuses=new LinkedHashMap<String,Long>();for(var s:CaseStatus.values())statuses.put(s.name(),0L);db.query("SELECT status,COUNT(*) n FROM legal_cases GROUP BY status",r->{statuses.put(r.getString("status"),r.getLong("n"));});return new Overview(totals,statuses,list(actor,null,null,null,0).items().stream().limit(5).toList());
 }
 public Account status(String actor,String id,boolean active,long version,String reason){guard(actor);if(reason==null||reason.isBlank()||reason.length()>300)throw new ApiException(HttpStatus.BAD_REQUEST,"Provide a short administrative reason (up to 300 characters).");var target=em.find(User.class,id,LockModeType.PESSIMISTIC_WRITE);if(target==null)throw new ApiException(HttpStatus.NOT_FOUND,"User not found.");if(target.getVersion()!=version)throw new ApiException(HttpStatus.CONFLICT,"This account changed. Refresh before continuing.");if(!active&&actor.equals(id))throw new ApiException(HttpStatus.CONFLICT,"You cannot deactivate your own administrator account.");if(!active&&target.getRole()==Role.ADMIN&&db.queryForObject("SELECT COUNT(*) FROM users WHERE role='ADMIN' AND active=TRUE",Long.class)<=1)throw new ApiException(HttpStatus.CONFLICT,"Keep at least one active administrator.");if(target.isActive()!=active){target.setActive(active);target.revokeTokens();users.flush();activity.saveAndFlush(new AdminActivity(actor,id,active?"USER_ACTIVATED":"USER_DEACTIVATED",reason.trim()));}return db.queryForObject(ACCOUNT_SELECT+" WHERE u.id=?",(r,n)->account(r),id);}
 public LawyerProfileResponse verify(String actor,String id,VerificationStatus status,long version){guard(actor);var result=profiles.verify(id,status,version);activity.saveAndFlush(new AdminActivity(actor,id,"LAWYER_"+status,"Professional profile verification updated."));return result;}
 public Events events(String actor,int page){actor(actor);var p=activity.findAll(PageRequest.of(page,15,Sort.by(Sort.Order.desc("createdAt"),Sort.Order.desc("id"))));return new Events(p.stream().map(e->new Event(e.getId(),e.getActorId(),e.getTargetId(),e.getAction(),e.getReason(),e.getCreatedAt())).toList(),p.getTotalElements(),p.getTotalPages());}
}
