package tn.iit.eventbooking.bookingservice.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import feign.FeignException;
import tn.iit.eventbooking.bookingservice.client.EventClient;
import tn.iit.eventbooking.bookingservice.client.EventInfo;
import tn.iit.eventbooking.bookingservice.client.UserClient;
import tn.iit.eventbooking.bookingservice.client.UserInfo;
import tn.iit.eventbooking.bookingservice.dto.BookingDTO;
import tn.iit.eventbooking.bookingservice.exception.ConflictException;
import tn.iit.eventbooking.bookingservice.exception.ResourceNotFoundException;
import tn.iit.eventbooking.bookingservice.exception.ServiceUnavailableException;
import tn.iit.eventbooking.bookingservice.model.Booking;
import tn.iit.eventbooking.bookingservice.repository.BookingRepository;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final UserClient userClient;
    private final EventClient eventClient;

    public BookingService(BookingRepository bookingRepository, UserClient userClient, EventClient eventClient) {
        this.bookingRepository = bookingRepository;
        this.userClient = userClient;
        this.eventClient = eventClient;
    }

    public List<BookingDTO> findAll() {
        List<Booking> bookings = bookingRepository.findAll();
        List<BookingDTO> result = new ArrayList<>();
        for (Booking booking : bookings) {
            result.add(toDTO(booking));
        }
        return result;
    }

    public BookingDTO findById(Long id) {
        return toDTO(findBooking(id));
    }

    public BookingDTO create(BookingDTO dto) {
        UserInfo user = findUser(dto.getUserId());
        EventInfo event = findEvent(dto.getEventId());
        int bookedSeats = 0;
        for (Booking booking : bookingRepository.findByEventId(event.getId())) {
            bookedSeats = bookedSeats + booking.getSeats();
        }
        int freeSeats = event.getRemainingSeats() - bookedSeats;
        if (dto.getSeats() > freeSeats) {
            throw new ConflictException("Not enough seats for event " + event.getId());
        }
        Booking booking = new Booking(user.getId(), user.getName(), event.getId(), event.getTitle(), dto.getSeats());
        Booking saved = bookingRepository.save(booking);
        return toDTO(saved);
    }

    private UserInfo findUser(Long userId) {
        try {
            return userClient.getUser(userId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("User " + userId + " not found");
        } catch (FeignException e) {
            throw new ServiceUnavailableException("User service is not available");
        }
    }

    private EventInfo findEvent(Long eventId) {
        try {
            return eventClient.getEvent(eventId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Event " + eventId + " not found");
        } catch (FeignException e) {
            throw new ServiceUnavailableException("Event service is not available");
        }
    }

    private Booking findBooking(Long id) {
        Optional<Booking> optional = bookingRepository.findById(id);
        if (optional.isEmpty()) {
            throw new ResourceNotFoundException("Booking " + id + " not found");
        }
        return optional.get();
    }

    private BookingDTO toDTO(Booking booking) {
        return new BookingDTO(booking.getId(), booking.getUserId(), booking.getUserName(),
                booking.getEventId(), booking.getEventTitle(), booking.getSeats());
    }
}
