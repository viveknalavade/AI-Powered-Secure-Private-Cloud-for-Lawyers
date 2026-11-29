package com.securelawyercloud.repository;

import com.securelawyercloud.dto.*;
import com.securelawyercloud.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class LawyerDirectoryRepository {
    private final JdbcTemplate jdbc;
    public LawyerDirectoryRepository(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    private static final String FROM="""
        FROM lawyers l JOIN users u ON u.id=l.user_id
        LEFT JOIN (SELECT lawyer_id,AVG(rating) average_rating,COUNT(*) review_count
                   FROM lawyer_reviews GROUP BY lawyer_id) r ON r.lawyer_id=l.id
        """;
    private static final String SELECT="""
        SELECT l.id,u.full_name,l.specialization,l.years_of_experience,l.address,l.city,l.state,l.languages,
          l.education,l.professional_experience,l.biography,l.bar_registration_number,l.consultation_type,
          l.consultation_fee,l.verification_status,l.available,r.average_rating,COALESCE(r.review_count,0) review_count,
          (l.profile_photo IS NOT NULL) has_photo,l.version
        """;
    private static final RowMapper<LawyerProfileResponse> MAPPER=(rs,row) -> new LawyerProfileResponse(
        rs.getString("id"),rs.getString("full_name"),rs.getString("specialization"),rs.getInt("years_of_experience"),
        rs.getString("address"),rs.getString("city"),rs.getString("state"),rs.getString("languages"),rs.getString("education"),
        rs.getString("professional_experience"),rs.getString("biography"),rs.getString("bar_registration_number"),
        rs.getString("consultation_type"),rs.getBigDecimal("consultation_fee"),rs.getString("verification_status"),
        rs.getBoolean("available"),rs.getObject("average_rating",Double.class),rs.getLong("review_count"),
        rs.getBoolean("has_photo"),rs.getLong("version"));
    private static String like(String value) { return "%"+value.strip().replace("!","!!").replace("%","!%").replace("_","!_")+"%"; }
    public PageResponse<LawyerProfileResponse> search(String q,String specialization,String location,Integer experience,
            Double rating,Boolean available,String consultation,String sort,int page,int size) {
        StringBuilder where=new StringBuilder(" WHERE u.active=TRUE");
        var args=new ArrayList<Object>();
        if(q!=null && !q.isBlank()) {
            where.append(" AND (u.full_name LIKE ? ESCAPE '!' OR l.specialization LIKE ? ESCAPE '!' OR l.biography LIKE ? ESCAPE '!')");
            args.add(like(q));args.add(like(q));args.add(like(q));
        }
        if(specialization!=null && !specialization.isBlank()) { where.append(" AND l.specialization=?"); args.add(specialization.strip()); }
        if(location!=null && !location.isBlank()) {
            where.append(" AND (l.city LIKE ? ESCAPE '!' OR l.state LIKE ? ESCAPE '!')"); args.add(like(location));args.add(like(location));
        }
        if(experience!=null) { where.append(" AND l.years_of_experience>=?");args.add(experience); }
        if(rating!=null && rating>0) { where.append(" AND COALESCE(r.average_rating,0)>=?");args.add(rating); }
        if(available!=null) { where.append(" AND l.available=?");args.add(available); }
        if(consultation!=null && !consultation.isBlank()) {
            if(!Set.of("ONLINE","OFFLINE","BOTH").contains(consultation)) throw new ApiException(HttpStatus.BAD_REQUEST,"Unknown consultation type.");
            where.append(consultation.equals("BOTH")?" AND l.consultation_type=?":" AND l.consultation_type IN (?, 'BOTH')"); args.add(consultation);
        }
        String order=switch(sort) {
            case "HIGHEST_RATED" -> "COALESCE(r.average_rating,0) DESC, COALESCE(r.review_count,0) DESC";
            case "MOST_EXPERIENCED" -> "l.years_of_experience DESC";
            case "MOST_RELEVANT" -> "l.available DESC, COALESCE(r.average_rating,0) DESC, l.years_of_experience DESC";
            default -> throw new ApiException(HttpStatus.BAD_REQUEST,"Unknown or unavailable sort option.");
        };
        long total=jdbc.queryForObject("SELECT COUNT(*) "+FROM+where,Long.class,args.toArray());
        args.add(size);args.add(page*size);
        var results=jdbc.query(SELECT+FROM+where+" ORDER BY "+order+",l.id ASC LIMIT ? OFFSET ?",MAPPER,args.toArray());
        return PageResponse.of(results,page,size,total);
    }
    public LawyerProfileResponse profile(String lawyerId,boolean discoverableOnly) {
        var rows=jdbc.query(SELECT+FROM+" WHERE l.id=?"+(discoverableOnly?" AND u.active=TRUE":""),MAPPER,lawyerId);
        if(rows.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND,"Lawyer profile not found.");
        return rows.getFirst();
    }
    public PageResponse<LawyerProfileResponse> verificationQueue(String status,int page,int size) {
        if(!Set.of("PENDING_VERIFICATION","VERIFIED","REJECTED").contains(status)) throw new ApiException(HttpStatus.BAD_REQUEST,"Unknown verification status.");
        long total=jdbc.queryForObject("SELECT COUNT(*) FROM lawyers WHERE verification_status=?",Long.class,status);
        return PageResponse.of(jdbc.query(SELECT+FROM+" WHERE l.verification_status=? ORDER BY l.created_at,l.id LIMIT ? OFFSET ?",
            MAPPER,status,size,page*size),page,size,total);
    }
    public PageResponse<ReviewResponse> reviews(String lawyerId,int page,int size) {
        long total=jdbc.queryForObject("SELECT COUNT(*) FROM lawyer_reviews WHERE lawyer_id=?",Long.class,lawyerId);
        return PageResponse.of(jdbc.query("SELECT id,rating,comment,created_at FROM lawyer_reviews WHERE lawyer_id=? ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?",
            (rs,row) -> new ReviewResponse(rs.getString("id"),rs.getInt("rating"),rs.getString("comment"),rs.getTimestamp("created_at").toInstant()),lawyerId,size,page*size),page,size,total);
    }
}
