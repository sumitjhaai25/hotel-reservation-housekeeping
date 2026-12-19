package com.hotel.repository;

import com.hotel.entity.Guest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface GuestRepository extends JpaRepository<Guest, Long> {
    Optional<Guest> findByGuestCodeIgnoreCase(String guestCode);
    boolean existsByGuestCodeIgnoreCaseAndGuestIdNot(String guestCode, Long guestId);

    @Query("""
        SELECT g FROM Guest g
        WHERE LOWER(g.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
           OR LOWER(g.guestCode) LIKE LOWER(CONCAT('%', :query, '%'))
           OR LOWER(g.phone) LIKE LOWER(CONCAT('%', :query, '%'))
           OR LOWER(COALESCE(g.email, '')) LIKE LOWER(CONCAT('%', :query, '%'))
        ORDER BY g.fullName ASC
        """)
    List<Guest> searchGuests(@Param("query") String query);
}
