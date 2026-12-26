package tn.iit.eventbooking.eventservice.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tn.iit.eventbooking.eventservice.model.Event;
import tn.iit.eventbooking.eventservice.repository.EventRepository;

@ExtendWith(MockitoExtension.class)
class DataInitializerTests {

    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private DataInitializer dataInitializer;

    @Test
    void runSeedsTwoDemoEventsWhenDatabaseIsEmpty() {
        when(eventRepository.count()).thenReturn(0L);

        dataInitializer.run();

        ArgumentCaptor<Event> captor = ArgumentCaptor.forClass(Event.class);
        verify(eventRepository, times(2)).save(captor.capture());

        Event devfest = captor.getAllValues().get(0);
        assertEquals("DevFest Tunis", devfest.getTitle());
        assertEquals("2026-12-20", devfest.getDate());
        assertEquals("IIT Tunis", devfest.getLocation());
        assertEquals(100, devfest.getCapacity().intValue());
        assertEquals(100, devfest.getRemainingSeats().intValue());

        Event workshop = captor.getAllValues().get(1);
        assertEquals("Spring Boot Workshop", workshop.getTitle());
        assertEquals("2026-12-28", workshop.getDate());
        assertEquals("IIT Tunis", workshop.getLocation());
        assertEquals(5, workshop.getCapacity().intValue());
        assertEquals(5, workshop.getRemainingSeats().intValue());
    }

    @Test
    void runDoesNothingWhenEventsAlreadyExist() {
        when(eventRepository.count()).thenReturn(2L);

        dataInitializer.run();

        verify(eventRepository, never()).save(any(Event.class));
    }
}
