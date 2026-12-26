import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Seat {
    public static final String AVAILABLE = "A";
    public static final String RESERVED = "R";
    public static final String BOOKED = "B";

    public static class Reservation {
        private final String passengerName;
        private final long reserveTime;

        public Reservation(String passengerName, long reserveTime) {
            this.passengerName = passengerName;
            this.reserveTime = reserveTime;
        }

        public String getPassengerName() {
            return passengerName;
        }

        public long getReserveTime() {
            return reserveTime;
        }

        public int secondsLeft(long timeout) {
            long remaining = timeout - (System.currentTimeMillis() - reserveTime);
            return (int) Math.max(0, (remaining + 999) / 1000);
        }
    }

    private final String id;
    private String status;
    private String passengerName; // Winning passenger once BOOKED
    private final List<Reservation> reservations;

    public Seat(String id) {
        this.id = id;
        this.status = AVAILABLE;
        this.passengerName = null;
        this.reservations = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public synchronized String getStatus() {
        return status;
    }

    public synchronized String getPassengerName() {
        if (status.equals(BOOKED)) {
            return passengerName;
        }
        if (!reservations.isEmpty()) {
            return reservations.get(0).getPassengerName();
        }
        return null;
    }

    public synchronized List<Reservation> getReservations() {
        return new ArrayList<>(reservations);
    }

    public synchronized int getReservationCount() {
        return reservations.size();
    }

    // Only one person can reserve the seat at a time if it is AVAILABLE.
    public synchronized boolean reserve(String name) {
        if (!status.equals(AVAILABLE)) {
            return false;
        }
        reservations.clear();
        reservations.add(new Reservation(name, System.currentTimeMillis()));
        status = RESERVED;
        return true;
    }

    public synchronized List<String> removeExpiredReservations(long timeout) {
        List<String> expiredNames = new ArrayList<>();
        if (status.equals(BOOKED)) {
            return expiredNames;
        }

        long now = System.currentTimeMillis();
        Iterator<Reservation> it = reservations.iterator();
        while (it.hasNext()) {
            Reservation res = it.next();
            if (now - res.getReserveTime() >= timeout) {
                expiredNames.add(res.getPassengerName());
                it.remove();
            }
        }

        if (reservations.isEmpty() && status.equals(RESERVED)) {
            status = AVAILABLE;
            passengerName = null;
        }
        return expiredNames;
    }

    // Whichever reservation holder confirms payment first within their hold time gets the seat.
    public synchronized boolean confirmPayment(String name, long timeout) {
        if (status.equals(BOOKED)) {
            return false;
        }

        long now = System.currentTimeMillis();
        for (Reservation res : reservations) {
            if (res.getPassengerName().equals(name) && now - res.getReserveTime() < timeout) {
                status = BOOKED;
                passengerName = res.getPassengerName();
                reservations.clear();
                return true;
            }
        }
        return false;
    }

    // Used when loading previously saved bookings from the database.
    public synchronized void restoreBooked(String name) {
        status = BOOKED;
        passengerName = name;
        reservations.clear();
    }

    public synchronized void release() {
        status = AVAILABLE;
        passengerName = null;
        reservations.clear();
    }

    public synchronized int secondsLeft(long timeout) {
        int maxSeconds = 0;
        for (Reservation res : reservations) {
            maxSeconds = Math.max(maxSeconds, res.secondsLeft(timeout));
        }
        return maxSeconds;
    }
}
