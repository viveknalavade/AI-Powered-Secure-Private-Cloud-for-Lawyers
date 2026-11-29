package com.securelawyercloud.service;

import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import com.securelawyercloud.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.constraints.*;
import java.time.*;import java.net.URI;import java.util.*;

@Service @Transactional(isolation=Isolation.READ_COMMITTED)
public class MeetingService {
 private final NotificationService notifications;private final LegalCaseRepository cases;private final MeetingRepository meetings;private final CaseHistoryRepository history;private final JdbcTemplate db;private final EntityManager em;
 public MeetingService(LegalCaseRepository cases,MeetingRepository meetings,CaseHistoryRepository history,JdbcTemplate db,EntityManager em,NotificationService notifications){this.notifications=notifications;this.cases=cases;this.meetings=meetings;this.history=history;this.db=db;this.em=em;}
 public record Schedule(@NotNull Instant startsAt,@Min(15) @Max(240)int durationMinutes,@NotNull Meeting.Type type,@NotBlank @Size(max=500)String destination,@Size(max=2000)String notes){}
 public record View(String id,String caseId,String caseTitle,String lawyerName,String clientName,Instant startsAt,Instant endsAt,int durationMinutes,Meeting.Type type,String destination,String notes,Meeting.Status status,String responseNote,long version,boolean actionable){}
 public record PageView(List<View> items,long total,int totalPages,int page){}
 private static ApiException missing(){return new ApiException(HttpStatus.NOT_FOUND,"Meeting or case not found.");}
 private static ApiException conflict(String text){return new ApiException(HttpStatus.CONFLICT,text);}
 private LegalCase authorized(String user,String id,boolean lawyer){var c=cases.findById(id).orElseThrow(MeetingService::missing);if(!c.getLawyer().getUser().getId().equals(user)&&(lawyer||!c.getClient().getUser().getId().equals(user)))throw missing();return c;}
 private void lock(LegalCase c){
  // Serialize bookings for both participants across cases and app instances, in stable order.
  var ids=new TreeSet<>(List.of(c.getLawyer().getUser().getId(),c.getClient().getUser().getId()));
  for(String id:ids)db.queryForObject("SELECT id FROM users WHERE id=? FOR UPDATE",String.class,id);
  em.refresh(c,LockModeType.PESSIMISTIC_WRITE);
 }
 private void accepted(LegalCase c){if(!Set.of(CaseStatus.ACCEPTED,CaseStatus.MEETING_SCHEDULED,CaseStatus.IN_PROGRESS).contains(c.getStatus()))throw conflict("Meetings can be scheduled only after the lawyer accepts the case.");}
 private void validate(Schedule s){
  if(s==null||s.startsAt()==null||s.type()==null||s.durationMinutes()<15||s.durationMinutes()>240||s.destination()==null||s.destination().isBlank()||s.destination().length()>500||s.notes()!=null&&s.notes().length()>2000)throw new ApiException(HttpStatus.BAD_REQUEST,"Complete the meeting details; duration must be 15–240 minutes.");
  Instant now=Instant.now();if(!s.startsAt().isAfter(now.plusSeconds(60))||s.startsAt().isAfter(now.plus(Duration.ofDays(365))))throw new ApiException(HttpStatus.BAD_REQUEST,"Choose a time at least one minute ahead and within the next year.");
  if(s.type()==Meeting.Type.ONLINE){try{URI uri=URI.create(s.destination().trim());if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||!uri.getHost().contains(".")||uri.getUserInfo()!=null||uri.getPort()!=-1&&uri.getPort()!=443)throw new IllegalArgumentException();}catch(IllegalArgumentException e){throw new ApiException(HttpStatus.BAD_REQUEST,"Use a complete HTTPS video meeting link without embedded credentials.");}}
 }
 private View view(Meeting m){var c=m.getLegalCase();return new View(m.getId(),c.getId(),c.getTitle(),c.getLawyer().getUser().getFullName(),c.getClient().getUser().getFullName(),m.getStartsAt(),m.getEndsAt(),(int)Duration.between(m.getStartsAt(),m.getEndsAt()).toMinutes(),m.getType(),m.getDestination(),m.getNotes(),m.getStatus(),m.getResponseNote(),m.getVersion(),m.getStatus()!=Meeting.Status.CANCELLED&&m.getStartsAt().isAfter(Instant.now())&&Set.of(CaseStatus.ACCEPTED,CaseStatus.MEETING_SCHEDULED,CaseStatus.IN_PROGRESS).contains(c.getStatus()));}
 public PageView list(String user,String caseId,boolean upcoming,int page){if(caseId!=null)authorized(user,caseId,false);var rows=meetings.visible(user,caseId,upcoming,Instant.now(),PageRequest.of(page,10,Sort.by(upcoming?Sort.Direction.ASC:Sort.Direction.DESC,"startsAt").and(Sort.by("id"))));return new PageView(rows.stream().map(this::view).toList(),rows.getTotalElements(),rows.getTotalPages(),page);}
 public View create(String user,String caseId,String key,Schedule schedule){
  var c=authorized(user,caseId,true);lock(c);var prior=meetings.findByLegalCaseIdAndRequestKey(caseId,key);if(prior.isPresent())return view(prior.get());accepted(c);validate(schedule);checkOverlap(c,schedule,null);
  var m=new Meeting(c,key);m.schedule(schedule.startsAt(),schedule.durationMinutes(),schedule.type(),schedule.destination().trim(),schedule.notes());meetings.saveAndFlush(m);
  if(c.getStatus()==CaseStatus.ACCEPTED)c.recordReviewStatus(CaseStatus.MEETING_SCHEDULED,c.getDecisionNote());cases.flush();event(c,user,"Meeting "+m.getId()+" proposed for "+m.getStartsAt()+" (UTC). Awaiting client response.");notify(m,"MEETING_SCHEDULED",true,"Your lawyer proposed a meeting. Please confirm or request another time.");return view(m);
 }
 private void checkOverlap(LegalCase c,Schedule s,String exclude){if(meetings.conflicts(c.getLawyer().getUser().getId(),c.getClient().getUser().getId(),s.startsAt(),s.startsAt().plusSeconds(s.durationMinutes()*60L),exclude)>0)throw conflict("The lawyer or client already has a meeting at that time. Choose another slot.");}
 private Meeting editable(String user,String id,boolean lawyer,long version){var m=meetings.findById(id).orElseThrow(MeetingService::missing);var c=authorized(user,m.getLegalCase().getId(),lawyer);if(!lawyer&&!c.getClient().getUser().getId().equals(user))throw missing();lock(c);em.refresh(m,LockModeType.PESSIMISTIC_WRITE);if(m.getVersion()!=version)throw conflict("This meeting changed. Refresh before continuing.");accepted(c);if(m.getStatus()==Meeting.Status.CANCELLED||!m.getStartsAt().isAfter(Instant.now()))throw conflict("Cancelled or started meetings cannot be changed.");return m;}
 public View change(String user,String id,long version,Schedule schedule){var m=editable(user,id,true,version);validate(schedule);checkOverlap(m.getLegalCase(),schedule,id);m.schedule(schedule.startsAt(),schedule.durationMinutes(),schedule.type(),schedule.destination().trim(),schedule.notes());meetings.flush();event(m.getLegalCase(),user,"Meeting "+id+" changed to "+m.getStartsAt()+" (UTC). Client confirmation is required again.");notify(m,"MEETING_CHANGED",true,"Your meeting details changed. Please review and confirm the new proposal.");return view(m);}
 public View act(String user,String id,long version,String action,String note,boolean lawyer){
  if(lawyer&&!"CANCEL".equals(action)||!lawyer&&!Set.of("ACCEPT","REQUEST_RESCHEDULE").contains(action))throw new ApiException(HttpStatus.BAD_REQUEST,"Choose a valid meeting action.");
  if(note!=null&&note.length()>1000)throw new ApiException(HttpStatus.BAD_REQUEST,"Keep the response under 1,000 characters.");
  if("REQUEST_RESCHEDULE".equals(action)&&(note==null||note.isBlank()))throw new ApiException(HttpStatus.BAD_REQUEST,"Tell your lawyer which alternative dates or times work for you.");
  var m=editable(user,id,lawyer,version);var c=m.getLegalCase();
  Meeting.Status status=switch(action){case "CANCEL"->Meeting.Status.CANCELLED;case "ACCEPT"->Meeting.Status.CONFIRMED;default->Meeting.Status.RESCHEDULE_REQUESTED;};
  if(m.getStatus()==status)return view(m);
  m.respond(status,note==null?null:note.trim());meetings.flush();
  if(status==Meeting.Status.CANCELLED&&c.getStatus()==CaseStatus.MEETING_SCHEDULED&&meetings.active(c.getId(),Instant.now())==0){c.recordReviewStatus(CaseStatus.ACCEPTED,c.getDecisionNote());cases.flush();}
  event(c,user,"Meeting "+id+": "+status.name().replace('_',' ')+"."+(note==null||note.isBlank()?"":" "+note.trim()));notify(m,"MEETING_"+status,lawyer,switch(status){case CANCELLED->"Your lawyer cancelled a meeting. Open Meetings for the record.";case CONFIRMED->"Your client confirmed a meeting.";default->"Your client requested another meeting time. Review their suggested alternatives.";});return view(m);
 }
 private void notify(Meeting m,String type,boolean toClient,String message){var c=m.getLegalCase();notifications.publish(toClient?c.getClient().getUser().getId():c.getLawyer().getUser().getId(),c.getId(),m.getId(),type+":"+m.getId()+":"+m.getVersion(),type,message);}
 private void event(LegalCase c,String user,String note){history.saveAndFlush(new CaseHistory(c.getId(),user,c.getStatus(),note));}
}
