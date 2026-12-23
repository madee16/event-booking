package tn.iit.eventbooking.bookingservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import feign.FeignException;
import feign.Request;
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

@ExtendWith(MockitoExtension.class)
class BookingServiceTests {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private UserClient userClient;

    @Mock
    private EventClient eventClient;

    @InjectMocks
    private BookingService bookingService;

    @Test
    void createSavesBookingWhenEverythingIsValid() {
        BookingDTO dto = new BookingDTO(null, 1L, null, 2L, null, 2);
        when(userClient.getUser(1L)).thenReturn(user(1L, "Sara Ben Ali"));
        when(eventClient.getEvent(2L)).thenReturn(event(2L, "DevFest Tunis", 100, 100));
        when(bookingRepository.findByEventId(2L)).thenReturn(new ArrayList<>());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(call -> {
            Booking booking = call.getArgument(0);
            booking.setId(1L);
            return booking;
        });

        BookingDTO created = bookingService.create(dto);

        assertEquals(1L, created.getId().longValue());
        assertEquals(1L, created.getUserId().longValue());
        assertEquals("Sara Ben Ali", created.getUserName());
        assertEquals(2L, created.getEventId().longValue());
        assertEquals("DevFest Tunis", created.getEventTitle());
        assertEquals(2, created.getSeats().intValue());
    }

    @Test
    void createSubtractsAlreadyBookedSeatsFromRemainingSeats() {
        BookingDTO dto = new BookingDTO(null, 1L, null, 2L, null, 2);
        when(userClient.getUser(1L)).thenReturn(user(1L, "Sara Ben Ali"));
        when(eventClient.getEvent(2L)).thenReturn(event(2L, "DevFest Tunis", 5, 5));
        List<Booking> existing = new ArrayList<>();
        existing.add(booking(10L, 2L, 3));
        when(bookingRepository.findByEventId(2L)).thenReturn(existing);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(call -> {
            Booking booking = call.getArgument(0);
            booking.setId(11L);
            return booking;
        });

        BookingDTO created = bookingService.create(dto);

        assertEquals(11L, created.getId().longValue());
        assertEquals(2, created.getSeats().intValue());
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void createThrowsConflictWhenNotEnoughSeats() {
        BookingDTO dto = new BookingDTO(null, 1L, null, 2L, null, 3);
        when(userClient.getUser(1L)).thenReturn(user(1L, "Sara Ben Ali"));
        when(eventClient.getEvent(2L)).thenReturn(event(2L, "DevFest Tunis", 5, 5));
        List<Booking> existing = new ArrayList<>();
        existing.add(booking(10L, 2L, 3));
        when(bookingRepository.findByEventId(2L)).thenReturn(existing);

        ConflictException ex = assertThrows(ConflictException.class, () -> bookingService.create(dto));

        assertEquals("Not enough seats for event 2", ex.getMessage());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createThrowsConflictWhenEventIsFull() {
        BookingDTO dto = new BookingDTO(null, 1L, null, 2L, null, 1);
        when(userClient.getUser(1L)).thenReturn(user(1L, "Sara Ben Ali"));
        when(eventClient.getEvent(2L)).thenReturn(event(2L, "DevFest Tunis", 2, 2));
        List<Booking> existing = new ArrayList<>();
        existing.add(booking(10L, 2L, 2));
        when(bookingRepository.findByEventId(2L)).thenReturn(existing);

        ConflictException ex = assertThrows(ConflictException.class, () -> bookingService.create(dto));

        assertEquals("Not enough seats for event 2", ex.getMessage());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createThrowsNotFoundWhenUserDoesNotExist() {
        BookingDTO dto = new BookingDTO(null, 99L, null, 2L, null, 1);
        when(userClient.getUser(99L)).thenThrow(notFound("http://localhost:8081/api/users/99"));

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> bookingService.create(dto));

        assertEquals("User 99 not found", ex.getMessage());
        verify(eventClient, never()).getEvent(any());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createThrowsNotFoundWhenEventDoesNotExist() {
        BookingDTO dto = new BookingDTO(null, 1L, null, 99L, null, 1);
        when(userClient.getUser(1L)).thenReturn(user(1L, "Sara Ben Ali"));
        when(eventClient.getEvent(99L)).thenThrow(notFound("http://localhost:8082/api/events/99"));

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> bookingService.create(dto));

        assertEquals("Event 99 not found", ex.getMessage());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createThrowsServiceUnavailableWhenUserServiceIsDown() {
        BookingDTO dto = new BookingDTO(null, 1L, null, 2L, null, 1);
        when(userClient.getUser(1L)).thenThrow(serviceUnavailable("http://localhost:8081/api/users/1"));

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class, () -> bookingService.create(dto));

        assertEquals("User service is not available", ex.getMessage());
        verify(eventClient, never()).getEvent(any());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createThrowsServiceUnavailableWhenEventServiceIsDown() {
        BookingDTO dto = new BookingDTO(null, 1L, null, 2L, null, 1);
        when(userClient.getUser(1L)).thenReturn(user(1L, "Sara Ben Ali"));
        when(eventClient.getEvent(2L)).thenThrow(serviceUnavailable("http://localhost:8082/api/events/2"));

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class, () -> bookingService.create(dto));

        assertEquals("Event service is not available", ex.getMessage());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void findByIdReturnsBooking() {
        Booking booking = booking(10L, 2L, 2);
        when(bookingRepository.findById(10L)).thenReturn(Optional.of(booking));

        BookingDTO found = bookingService.findById(10L);

        assertEquals(10L, found.getId().longValue());
        assertEquals("DevFest Tunis", found.getEventTitle());
        assertEquals(2, found.getSeats().intValue());
    }

    @Test
    void findByIdThrowsNotFoundWhenBookingDoesNotExist() {
        when(bookingRepository.findById(42L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> bookingService.findById(42L));

        assertEquals("Booking 42 not found", ex.getMessage());
    }

    @Test
    void findAllReturnsAllBookings() {
        List<Booking> bookings = new ArrayList<>();
        bookings.add(booking(10L, 2L, 2));
        bookings.add(booking(11L, 3L, 1));
        when(bookingRepository.findAll()).thenReturn(bookings);

        List<BookingDTO> result = bookingService.findAll();

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).getEventId().longValue());
        assertEquals(3L, result.get(1).getEventId().longValue());
    }

    private UserInfo user(Long id, String name) {
        UserInfo user = new UserInfo();
        user.setId(id);
        user.setName(name);
        user.setEmail("sara@iit.tn");
        return user;
    }

    private EventInfo event(Long id, String title, int capacity, int remainingSeats) {
        EventInfo event = new EventInfo();
        event.setId(id);
        event.setTitle(title);
        event.setDate("2026-12-20");
        event.setLocation("IIT");
        event.setCapacity(capacity);
        event.setRemainingSeats(remainingSeats);
        return event;
    }

    private Booking booking(Long id, Long eventId, int seats) {
        Booking booking = new Booking(1L, "Sara Ben Ali", eventId, "DevFest Tunis", seats);
        booking.setId(id);
        return booking;
    }

    private Request request(String url) {
        return Request.create(Request.HttpMethod.GET, url, Map.of(), null, StandardCharsets.UTF_8);
    }

    private FeignException.NotFound notFound(String url) {
        return new FeignException.NotFound("Not Found", request(url), null, Map.of());
    }

    private FeignException.ServiceUnavailable serviceUnavailable(String url) {
        return new FeignException.ServiceUnavailable("Service Unavailable", request(url), null, Map.of());
    }
}
