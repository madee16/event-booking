package tn.iit.eventbooking.eventservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.eventbooking.eventservice.model.Event;

public interface EventRepository extends JpaRepository<Event, Long> {
}
