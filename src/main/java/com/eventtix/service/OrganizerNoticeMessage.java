package com.eventtix.service;

import com.eventtix.domain.Event;

/** A short note for the organiser, for example "sold out". */
public class OrganizerNoticeMessage extends TicketMessage {
    private final Event event;
    private final String text;

    public OrganizerNoticeMessage(DeliveryChannel channel, Event event, String text) {
        super(channel);
        this.event = event;
        this.text = text;
    }

    @Override public String subject() { return event.name() + ": " + text; }

    @Override public String body() { return text + " (event " + event.id() + ")"; }
}
