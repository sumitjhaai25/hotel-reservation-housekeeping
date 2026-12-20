package com.hotel;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.entity.*;
import com.hotel.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HotelWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private HousekeepingTaskRepository housekeepingTaskRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private RoomTypeRepository roomTypeRepository;

    @Autowired
    private GuestRepository guestRepository;

    @BeforeEach
    void cleanDatabase() {
        housekeepingTaskRepository.deleteAll();
        reservationRepository.deleteAll();
        roomRepository.deleteAll();
        roomTypeRepository.deleteAll();
        guestRepository.deleteAll();
    }

    @Test
    void endToEndReservationAvailabilityCheckInCheckOutAndHousekeeping() throws Exception {
        // 1. Create RoomType
        RoomType typeReq = new RoomType();
        typeReq.setTypeName("Deluxe");
        typeReq.setDescription("Deluxe room");
        typeReq.setBaseRate(new BigDecimal("150.00"));
        typeReq.setMaxOccupancy(3);

        String typeJson = mockMvc.perform(post("/api/room-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(typeReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomTypeId").exists())
                .andReturn().getResponse().getContentAsString();
        RoomType savedType = objectMapper.readValue(typeJson, RoomType.class);

        // 2. Create Room
        Room roomReq = new Room();
        roomReq.setRoomNumber("101");
        roomReq.setFloor(1);
        roomReq.setRoomType(savedType);
        roomReq.setRoomStatus(RoomStatus.READY);
        roomReq.setActive(true);

        String roomJson = mockMvc.perform(post("/api/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomId").exists())
                .andReturn().getResponse().getContentAsString();
        Room savedRoom = objectMapper.readValue(roomJson, Room.class);

        // 3. Create Guest
        Guest guestReq = new Guest();
        guestReq.setGuestCode("G-001");
        guestReq.setFullName("Anita Rao");
        guestReq.setPhone("9876543210");
        guestReq.setEmail("anita@example.com");

        String guestJson = mockMvc.perform(post("/api/guests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(guestReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.guestId").exists())
                .andReturn().getResponse().getContentAsString();
        Guest savedGuest = objectMapper.readValue(guestJson, Guest.class);

        LocalDate checkIn = LocalDate.now().plusDays(1);
        LocalDate checkOut = LocalDate.now().plusDays(4);

        // 4. Verify room is available before booking
        mockMvc.perform(get("/api/rooms/availability")
                        .param("from", checkIn.toString())
                        .param("to", checkOut.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].roomNumber").value("101"));

        // 5. Create Reservation
        Reservation resReq = new Reservation();
        resReq.setReservationNumber("RES-101");
        resReq.setGuest(savedGuest);
        resReq.setRoom(savedRoom);
        resReq.setCheckInDate(checkIn);
        resReq.setCheckOutDate(checkOut);
        resReq.setGuestCount(2);

        String resJson = mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.totalAmount").value(450.00))
                .andReturn().getResponse().getContentAsString();
        Reservation savedRes = objectMapper.readValue(resJson, Reservation.class);

        // 6. Verify room is unavailable for overlapping dates
        mockMvc.perform(get("/api/rooms/availability")
                        .param("from", checkIn.plusDays(1).toString())
                        .param("to", checkOut.plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 7. Attempt overlapping reservation -> rejected with 409 Conflict
        Reservation overlapReq = new Reservation();
        overlapReq.setReservationNumber("RES-102");
        overlapReq.setGuest(savedGuest);
        overlapReq.setRoom(savedRoom);
        overlapReq.setCheckInDate(checkIn.plusDays(1));
        overlapReq.setCheckOutDate(checkOut.plusDays(1));
        overlapReq.setGuestCount(1);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overlapReq)))
                .andExpect(status().isConflict());

        // 8. Check-in -> Room becomes OCCUPIED
        mockMvc.perform(post("/api/reservations/" + savedRes.getReservationId() + "/check-in"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("CHECKED_IN"))
                .andExpect(jsonPath("$.room.roomStatus").value("OCCUPIED"));

        // 9. Check-out -> Room becomes CLEANING & HousekeepingTask created
        mockMvc.perform(post("/api/reservations/" + savedRes.getReservationId() + "/check-out"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("CHECKED_OUT"))
                .andExpect(jsonPath("$.room.roomStatus").value("CLEANING"));

        String tasksJson = mockMvc.perform(get("/api/housekeeping-tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].taskStatus").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        HousekeepingTask[] tasks = objectMapper.readValue(tasksJson, HousekeepingTask[].class);

        // 10. Complete HousekeepingTask -> Room becomes READY
        mockMvc.perform(post("/api/housekeeping-tasks/" + tasks[0].getTaskId() + "/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.room.roomStatus").value("READY"));
    }

    @Test
    void supportsUpdateGuestSearchCancelAndReferentialDeleteGuards() throws Exception {
        // Create RoomType, Room, Guest
        RoomType typeReq = new RoomType();
        typeReq.setTypeName("Standard");
        typeReq.setBaseRate(new BigDecimal("100.00"));
        typeReq.setMaxOccupancy(2);
        RoomType savedType = objectMapper.readValue(
                mockMvc.perform(post("/api/room-types")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(typeReq)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString(),
                RoomType.class);

        Room roomReq = new Room();
        roomReq.setRoomNumber("201");
        roomReq.setFloor(2);
        roomReq.setRoomType(savedType);
        roomReq.setRoomStatus(RoomStatus.READY);
        roomReq.setActive(true);
        Room savedRoom = objectMapper.readValue(
                mockMvc.perform(post("/api/rooms")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(roomReq)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString(),
                Room.class);

        Guest guestReq = new Guest();
        guestReq.setGuestCode("G-200");
        guestReq.setFullName("Karan Mehta");
        guestReq.setPhone("9988776655");
        Guest savedGuest = objectMapper.readValue(
                mockMvc.perform(post("/api/guests")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(guestReq)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString(),
                Guest.class);

        // Update Guest & verify search
        savedGuest.setFullName("Karan S. Mehta");
        mockMvc.perform(put("/api/guests/" + savedGuest.getGuestId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(savedGuest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Karan S. Mehta"));

        mockMvc.perform(get("/api/guests").param("search", "Mehta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Create Reservation, modify dates, then cancel
        Reservation resReq = new Reservation();
        resReq.setReservationNumber("RES-201");
        resReq.setGuest(savedGuest);
        resReq.setRoom(savedRoom);
        resReq.setCheckInDate(LocalDate.now().plusDays(5));
        resReq.setCheckOutDate(LocalDate.now().plusDays(7));
        resReq.setGuestCount(1);
        Reservation savedRes = objectMapper.readValue(
                mockMvc.perform(post("/api/reservations")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(resReq)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString(),
                Reservation.class);

        savedRes.setCheckOutDate(LocalDate.now().plusDays(8));
        mockMvc.perform(put("/api/reservations/" + savedRes.getReservationId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(savedRes)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(300.00));

        // Referential integrity: cannot delete RoomType with Room, or Room with Reservation
        mockMvc.perform(delete("/api/room-types/" + savedType.getRoomTypeId()))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/rooms/" + savedRoom.getRoomId()))
                .andExpect(status().isConflict());

        // Cancel reservation and delete it
        mockMvc.perform(post("/api/reservations/" + savedRes.getReservationId() + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("CANCELLED"));

        mockMvc.perform(delete("/api/reservations/" + savedRes.getReservationId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void rejectsInvalidInputsWithBadRequest() throws Exception {
        RoomType invalid = new RoomType();
        invalid.setTypeName("");
        invalid.setBaseRate(new BigDecimal("-5.00"));
        invalid.setMaxOccupancy(0);

        mockMvc.perform(post("/api/room-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.typeName").exists())
                .andExpect(jsonPath("$.fieldErrors.baseRate").exists())
                .andExpect(jsonPath("$.fieldErrors.maxOccupancy").exists());
    }
}
