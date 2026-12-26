package tn.iit.eventbooking.eventservice.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import tn.iit.eventbooking.eventservice.dto.EventDTO;
import tn.iit.eventbooking.eventservice.exception.BadRequestException;
import tn.iit.eventbooking.eventservice.exception.ConflictException;
import tn.iit.eventbooking.eventservice.exception.ResourceNotFoundException;
import tn.iit.eventbooking.eventservice.model.Event;
import tn.iit.eventbooking.eventservice.repository.EventRepository;

@Service
public class EventService {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public List<EventDTO> findAll() {
        List<Event> events = eventRepository.findAll();
        List<EventDTO> result = new ArrayList<>();
        for (Event event : events) {
            result.add(toDTO(event));
        }
        return result;
    }

    public EventDTO findById(Long id) {
        return toDTO(findEvent(id));
    }

    public EventDTO create(EventDTO dto) {
        String title = dto.getTitle().trim();
        String date = dto.getDate().trim();
        if (eventRepository.existsByTitleAndDate(title, date)) {
            throw new ConflictException("Event " + title + " on " + date + " already exists");
        }

        int capacity = dto.getCapacity();
        int remainingSeats = dto.getRemainingSeats() != null ? dto.getRemainingSeats() : capacity;
        validateSeats(capacity, remainingSeats);

        Event event = new Event(
                title,
                date,
                dto.getLocation().trim(),
                capacity,
                remainingSeats
        );
        Event saved = eventRepository.save(event);
        return toDTO(saved);
    }

    public EventDTO update(Long id, EventDTO dto) {
        Event existing = findEvent(id);
        String title = dto.getTitle().trim();
        String date = dto.getDate().trim();
        if (eventRepository.existsByTitleAndDateAndIdNot(title, date, id)) {
            throw new ConflictException("Event " + title + " on " + date + " already exists");
        }

        int capacity = dto.getCapacity();
        int remainingSeats = dto.getRemainingSeats() != null
                ? dto.getRemainingSeats()
                : Math.min(existing.getRemainingSeats(), capacity);
        validateSeats(capacity, remainingSeats);

        existing.setTitle(title);
        existing.setDate(date);
        existing.setLocation(dto.getLocation().trim());
        existing.setCapacity(capacity);
        existing.setRemainingSeats(remainingSeats);

        Event saved = eventRepository.save(existing);
        return toDTO(saved);
    }

    public void delete(Long id) {
        Event existing = findEvent(id);
        eventRepository.delete(existing);
    }

    private void validateSeats(int capacity, int remainingSeats) {
        if (remainingSeats < 0) {
            throw new BadRequestException("Remaining seats cannot be negative");
        }
        if (remainingSeats > capacity) {
            throw new BadRequestException("Remaining seats cannot exceed capacity");
        }
    }

    private Event findEvent(Long id) {
        Optional<Event> optional = eventRepository.findById(id);
        if (optional.isEmpty()) {
            throw new ResourceNotFoundException("Event " + id + " not found");
        }
        return optional.get();
    }

    private EventDTO toDTO(Event event) {
        return new EventDTO(
                event.getId(),
                event.getTitle(),
                event.getDate(),
                event.getLocation(),
                event.getCapacity(),
                event.getRemainingSeats()
        );
    }
}
