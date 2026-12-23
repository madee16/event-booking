package tn.iit.eventbooking.bookingservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class BookingDTO {

    private Long id;

    @NotNull(message = "User id is required")
    private Long userId;

    private String userName;

    @NotNull(message = "Event id is required")
    private Long eventId;

    private String eventTitle;

    @NotNull(message = "Seats is required")
    @Min(value = 1, message = "Seats must be at least 1")
    private Integer seats;

    public BookingDTO() {
    }

    public BookingDTO(Long id, Long userId, String userName, Long eventId, String eventTitle, Integer seats) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.seats = seats;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public void setEventTitle(String eventTitle) {
        this.eventTitle = eventTitle;
    }

    public Integer getSeats() {
        return seats;
    }

    public void setSeats(Integer seats) {
        this.seats = seats;
    }
}
