package com.example.permit.schedule;

/** 予定表に予約を入れられなかった（タイムアウトなど）。原因の例外を cause に持つ。 */
public class ReservationFailedException extends ReviewScheduleException {

    private final Reservation reservation;

    public ReservationFailedException(Reservation reservation, Throwable cause) {
        super("予定表に予約を入れられませんでした: " + reservation, cause);
        this.reservation = reservation;
    }

    public Reservation getReservation() {
        return reservation;
    }
}
