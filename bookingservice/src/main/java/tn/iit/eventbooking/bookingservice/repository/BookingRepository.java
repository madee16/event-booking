package tn.iit.eventbooking.bookingservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.iit.eventbooking.bookingservice.model.Booking;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByEventId(Long eventId);
}
