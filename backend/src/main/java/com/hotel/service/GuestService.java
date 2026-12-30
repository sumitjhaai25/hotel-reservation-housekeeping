package com.hotel.service;

import com.hotel.entity.Guest;
import com.hotel.exception.BusinessRuleException;
import com.hotel.exception.ResourceNotFoundException;
import com.hotel.repository.GuestRepository;
import com.hotel.repository.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class GuestService {

    private final GuestRepository guestRepository;
    private final ReservationRepository reservationRepository;
    private final NotificationService notificationService;

    public GuestService(GuestRepository guestRepository,
                        ReservationRepository reservationRepository,
                        NotificationService notificationService) {
        this.guestRepository = guestRepository;
        this.reservationRepository = reservationRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<Guest> findAll(String search) {
        if (search != null && !search.trim().isEmpty()) {
            return guestRepository.searchGuests(search.trim());
        }
        return guestRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Guest findById(Long id) {
        return guestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Guest not found with id: " + id));
    }

    public Guest create(Guest guest) {
        String code = guest.getGuestCode().trim();
        if (guestRepository.findByGuestCodeIgnoreCase(code).isPresent()) {
            throw new BusinessRuleException("Guest code '" + code + "' already exists", HttpStatus.CONFLICT);
        }
        guest.setGuestId(null);
        guest.setGuestCode(code);
        Guest saved = guestRepository.save(guest);
        notificationService.notifyGuestRegistered(saved);
        return saved;
    }

    public Guest update(Long id, Guest updated) {
        Guest existing = findById(id);
        String code = updated.getGuestCode().trim();
        if (guestRepository.existsByGuestCodeIgnoreCaseAndGuestIdNot(code, id)) {
            throw new BusinessRuleException("Guest code '" + code + "' already exists", HttpStatus.CONFLICT);
        }
        existing.setGuestCode(code);
        existing.setFullName(updated.getFullName().trim());
        existing.setPhone(updated.getPhone().trim());
        existing.setEmail(updated.getEmail());
        existing.setAddress(updated.getAddress());
        existing.setIdentityType(updated.getIdentityType());
        existing.setIdentityReference(updated.getIdentityReference());
        return guestRepository.save(existing);
    }

    public void delete(Long id) {
        Guest existing = findById(id);
        if (reservationRepository.existsByGuestGuestId(id)) {
            throw new BusinessRuleException("Cannot delete Guest '" + existing.getFullName() + "' because reservations exist", HttpStatus.CONFLICT);
        }
        guestRepository.delete(existing);
    }
}
