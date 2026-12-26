package tn.iit.eventbooking.eventservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.eventbooking.eventservice.model.Event;

public interface EventRepository extends JpaRepository<Event, Long> {

    boolean existsByTitleAndDate(String title, String date);

    boolean existsByTitleAndDateAndIdNot(String title, String date, Long id);
}
