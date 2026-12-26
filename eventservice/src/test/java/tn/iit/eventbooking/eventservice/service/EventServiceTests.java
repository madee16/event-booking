package tn.iit.eventbooking.eventservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tn.iit.eventbooking.eventservice.dto.EventDTO;
import tn.iit.eventbooking.eventservice.exception.BadRequestException;
import tn.iit.eventbooking.eventservice.exception.ConflictException;
import tn.iit.eventbooking.eventservice.exception.ResourceNotFoundException;
import tn.iit.eventbooking.eventservice.model.Event;
import tn.iit.eventbooking.eventservice.repository.EventRepository;

@ExtendWith(MockitoExtension.class)
class EventServiceTests {

    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private EventService eventService;

    @Test
    void createDefaultsRemainingSeatsToCapacityWhenOmitted() {
        EventDTO dto = new EventDTO(null, "DevFest Tunis", "2026-12-20", "IIT", 100, null);
        when(eventRepository.save(any(Event.class))).thenAnswer(call -> {
            Event event = call.getArgument(0);
            event.setId(1L);
            return event;
        });

        EventDTO created = eventService.create(dto);

        assertEquals(1L, created.getId().longValue());
        assertEquals("DevFest Tunis", created.getTitle());
        assertEquals("2026-12-20", created.getDate());
        assertEquals("IIT", created.getLocation());
        assertEquals(100, created.getCapacity().intValue());
        assertEquals(100, created.getRemainingSeats().intValue());
    }

    @Test
    void createAcceptsExplicitRemainingSeatsWithinCapacity() {
        EventDTO dto = new EventDTO(null, "Spring Workshop", "2026-12-28", "Room B2", 50, 35);
        when(eventRepository.save(any(Event.class))).thenAnswer(call -> {
            Event event = call.getArgument(0);
            event.setId(2L);
            return event;
        });

        EventDTO created = eventService.create(dto);

        assertEquals(2L, created.getId().longValue());
        assertEquals(50, created.getCapacity().intValue());
        assertEquals(35, created.getRemainingSeats().intValue());
    }

    @Test
    void createThrowsBadRequestWhenRemainingSeatsExceedCapacity() {
        EventDTO dto = new EventDTO(null, "Cloud Day", "2027-01-15", "IIT", 30, 40);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> eventService.create(dto));

        assertEquals("Remaining seats cannot exceed capacity", ex.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void createThrowsConflictWhenTitleAndDateAlreadyExist() {
        EventDTO dto = new EventDTO(null, "DevFest Tunis", "2026-12-20", "IIT", 100, null);
        when(eventRepository.existsByTitleAndDate("DevFest Tunis", "2026-12-20")).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class, () -> eventService.create(dto));

        assertEquals("Event DevFest Tunis on 2026-12-20 already exists", ex.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void findAllReturnsAllEvents() {
        List<Event> events = new ArrayList<>();
        events.add(event(1L, "DevFest Tunis", 100, 80));
        events.add(event(2L, "AI Summit", 60, 60));
        when(eventRepository.findAll()).thenReturn(events);

        List<EventDTO> result = eventService.findAll();

        assertEquals(2, result.size());
        assertEquals("DevFest Tunis", result.get(0).getTitle());
        assertEquals("AI Summit", result.get(1).getTitle());
    }

    @Test
    void findByIdReturnsEvent() {
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event(1L, "DevFest Tunis", 100, 80)));

        EventDTO found = eventService.findById(1L);

        assertEquals(1L, found.getId().longValue());
        assertEquals("DevFest Tunis", found.getTitle());
        assertEquals(80, found.getRemainingSeats().intValue());
    }

    @Test
    void findByIdThrowsNotFoundWhenEventDoesNotExist() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> eventService.findById(99L));

        assertEquals("Event 99 not found", ex.getMessage());
    }

    @Test
    void updateModifiesEventAndKeepsRemainingSeatsWhenOmitted() {
        Event existing = event(1L, "Old Title", 100, 60);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.save(any(Event.class))).thenAnswer(call -> call.getArgument(0));

        EventDTO dto = new EventDTO(null, "New Title", "2026-12-25", "Auditorium", 120, null);
        EventDTO updated = eventService.update(1L, dto);

        assertEquals(1L, updated.getId().longValue());
        assertEquals("New Title", updated.getTitle());
        assertEquals("Auditorium", updated.getLocation());
        assertEquals(120, updated.getCapacity().intValue());
        assertEquals(60, updated.getRemainingSeats().intValue());
    }

    @Test
    void updateClampsRemainingSeatsWhenCapacityIsLoweredWithoutRemainingSeats() {
        Event existing = event(1L, "DevFest Tunis", 100, 80);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.save(any(Event.class))).thenAnswer(call -> call.getArgument(0));

        EventDTO dto = new EventDTO(null, "DevFest Tunis", "2026-12-20", "IIT", 50, null);
        EventDTO updated = eventService.update(1L, dto);

        assertEquals(50, updated.getCapacity().intValue());
        assertEquals(50, updated.getRemainingSeats().intValue());
    }

    @Test
    void updateThrowsConflictWhenAnotherEventHasSameTitleAndDate() {
        Event existing = event(1L, "Old Title", 100, 60);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByTitleAndDateAndIdNot("DevFest Tunis", "2026-12-20", 1L)).thenReturn(true);

        EventDTO dto = new EventDTO(null, "DevFest Tunis", "2026-12-20", "IIT", 100, null);

        ConflictException ex = assertThrows(ConflictException.class, () -> eventService.update(1L, dto));

        assertEquals("Event DevFest Tunis on 2026-12-20 already exists", ex.getMessage());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void updateThrowsNotFoundWhenEventDoesNotExist() {
        when(eventRepository.findById(42L)).thenReturn(Optional.empty());

        EventDTO dto = new EventDTO(null, "Ghost Event", "2026-12-20", "IIT", 10, 10);

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> eventService.update(42L, dto));

        assertEquals("Event 42 not found", ex.getMessage());
    }

    @Test
    void deleteRemovesExistingEvent() {
        Event existing = event(1L, "DevFest Tunis", 100, 80);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));

        eventService.delete(1L);

        verify(eventRepository).delete(existing);
    }

    @Test
    void deleteThrowsNotFoundWhenEventDoesNotExist() {
        when(eventRepository.findById(42L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> eventService.delete(42L));

        assertEquals("Event 42 not found", ex.getMessage());
        verify(eventRepository, never()).delete(any(Event.class));
    }

    private Event event(Long id, String title, int capacity, int remainingSeats) {
        Event event = new Event(title, "2026-12-20", "IIT", capacity, remainingSeats);
        event.setId(id);
        return event;
    }
}
