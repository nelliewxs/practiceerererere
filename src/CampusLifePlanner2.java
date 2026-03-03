import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// ==========================
// CampusLife Planner 2.0
// Inheritance + Polymorphism
// ==========================
public class CampusLifePlanner2 {
    public static void main(String[] args) {
        // Mix of different item types stored in ONE collection of base type
        List<PlanItem> items = new ArrayList<>();

        items.add(new Assignment(
                "OOP HW: Inheritance & Polymorphism",
                LocalDateTime.now().plusHours(30),
                180,  // estimated minutes
                0.2   // progress 0..1
        ));

        items.add(new ExamPreparation(
                "Biology Midterm Prep",
                LocalDateTime.now().plusDays(3),
                240,
                0.35,
                50 // confidence 0..100
        ));

        items.add(new ClubEvent(
                "Robotics Club Meeting",
                LocalDateTime.now().plusHours(6),
                90,
                "Room 204"
        ));

        // Print all items using overridden behavior (polymorphism)
        System.out.println("=== ALL PLAN ITEMS ===");
        for (PlanItem item : items) {
            System.out.println(item.display()); // polymorphic call
        }

        // Mark at least one item as completed and show updated urgency
        System.out.println("\n=== MARK ONE ITEM AS COMPLETED ===");
        items.get(2).markCompleted(); // club event completed
        System.out.println(items.get(2).display());

        // Simple summarizing tasks:
        // 1) total remaining time (minutes) for incomplete items
        // 2) most urgent activity among incomplete items
        int totalRemainingMinutes = items.stream()
                .filter(i -> !i.isCompleted())
                .mapToInt(PlanItem::getEstimatedMinutes)
                .sum();

        PlanItem mostUrgent = items.stream()
                .filter(i -> !i.isCompleted())
                .max(Comparator.comparingDouble(PlanItem::urgencyScore))
                .orElse(null);

        System.out.println("\n=== SUMMARY ===");
        System.out.println("Total remaining estimated time: " + totalRemainingMinutes + " minutes");
        if (mostUrgent != null) {
            System.out.println("Most urgent: " + mostUrgent.getTitle()
                    + " (" + mostUrgent.getCategory() + "), urgency=" + format2(mostUrgent.urgencyScore()));
        } else {
            System.out.println("Most urgent: none (all completed)");
        }
    }

    private static String format2(double v) {
        return String.format("%.2f", v);
    }
}

// --------------------------
// Base class (Superclass)
// --------------------------
abstract class PlanItem {
    private final String title;
    private final LocalDateTime scheduledTime;     // when it happens / due date
    private final int estimatedMinutes;            // estimated time required
    private boolean completed;

    protected PlanItem(String title, LocalDateTime scheduledTime, int estimatedMinutes) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("title is required");
        if (scheduledTime == null) throw new IllegalArgumentException("scheduledTime is required");
        if (estimatedMinutes <= 0) throw new IllegalArgumentException("estimatedMinutes must be > 0");

        this.title = title;
        this.scheduledTime = scheduledTime;
        this.estimatedMinutes = estimatedMinutes;
        this.completed = false;
    }

    // Shared behavior
    public String getTitle() { return title; }
    public LocalDateTime getScheduledTime() { return scheduledTime; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public boolean isCompleted() { return completed; }

    public void markCompleted() { this.completed = true; }

    public Duration timeUntil() {
        return Duration.between(LocalDateTime.now(), scheduledTime);
    }protected String formatWhen() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return scheduledTime.format(fmt);
    }

    protected String formatTimeLeft() {
        Duration d = timeUntil();
        long minutes = d.toMinutes();
        if (minutes <= 0) return "OVERDUE";

        long hours = minutes / 60;
        long mins = minutes % 60;
        long days = hours / 24;
        long remHours = hours % 24;

        if (days > 0) return days + "d " + remHours + "h";
        if (hours > 0) return hours + "h " + mins + "m";
        return mins + "m";
    }

    // Must be overridden to show polymorphism
    public abstract String getCategory();
    public abstract double urgencyScore(); // higher = more urgent

    // Can be overridden; default display uses overridden methods inside (polymorphism!)
    public String display() {
        return "[" + getCategory() + "] " + title
                + "\n  When: " + formatWhen() + " (in " + formatTimeLeft() + ")"
                + "\n  Est: " + estimatedMinutes + " min"
                + "\n  Status: " + (completed ? "COMPLETED ✅" : "INCOMPLETE ⏳")
                + "\n  Urgency: " + String.format("%.2f", urgencyScore())
                + "\n";
    }
}

// --------------------------
// Subclass 1: Assignment
// --------------------------
class Assignment extends PlanItem {
    private final double progress; // 0..1

    public Assignment(String title, LocalDateTime dueTime, int estimatedMinutes, double progress) {
        super(title, dueTime, estimatedMinutes);
        this.progress = clamp(progress);
    }

    @Override
    public String getCategory() {
        return "Assignment";
    }

    @Override
    public double urgencyScore() {
        if (isCompleted()) return 0.0;

        // Idea: urgency rises when:
        // - time left gets smaller
        // - remaining work is larger
        // Score ~ remainingMinutes / hoursLeft (bounded)
        long minutesLeft = timeUntil().toMinutes();
        if (minutesLeft <= 0) return 9999.0; // overdue -> extremely urgent

        double remainingMinutes = getEstimatedMinutes() * (1.0 - progress);
        double hoursLeft = Math.max(1.0, minutesLeft / 60.0);

        double raw = remainingMinutes / hoursLeft; // bigger = more urgent
        return Math.min(raw, 999.0);
    }

    @Override
    public String display() {
        return super.display()
                + "  Progress: " + Math.round(progress * 100) + "%\n";
    }

    private static double clamp(double x) {
        return Math.max(0.0, Math.min(1.0, x));
    }
}

// --------------------------
// Subclass 2: ExamPreparation
// --------------------------
class ExamPreparation extends PlanItem {
    private final double progress;      // 0..1
    private final int confidence;       // 0..100

    public ExamPreparation(String title, LocalDateTime examTime, int estimatedMinutes,
                           double progress, int confidence) {
        super(title, examTime, estimatedMinutes);
        this.progress = clamp(progress);
        this.confidence = clampInt(confidence);
    }

    @Override
    public String getCategory() {
        return "Exam Prep";
    }

    @Override
    public double urgencyScore() {
        if (isCompleted()) return 0.0;

        long minutesLeft = timeUntil().toMinutes();
        if (minutesLeft <= 0) return 9999.0;

        // Exam urgency depends more on low confidence and time left.
        // Lower confidence -> bigger multiplier.
        double confidenceFactor = 1.0 + (100 - confidence) / 50.0; // 1.0..3.0
        double remainingMinutes = getEstimatedMinutes() * (1.0 - progress);

        double hoursLeft = Math.max(1.0, minutesLeft / 60.0);
        double raw = (remainingMinutes / hoursLeft) * confidenceFactor;

        return Math.min(raw, 999.0);
    }

    @Override
    public String display() {
        return super.display()
                + "  Progress: " + Math.round(progress * 100) + "%\n"
                + "  Confidence: " + confidence + "/100\n";}

    private static double clamp(double x) {
        return Math.max(0.0, Math.min(1.0, x));
    }
    private static int clampInt(int x) {
        return Math.max(0, Math.min(100, x));
    }
}

// --------------------------
// Subclass 3: ClubEvent
// --------------------------
class ClubEvent extends PlanItem {
    private final String location;

    public ClubEvent(String title, LocalDateTime eventTime, int estimatedMinutes, String location) {
        super(title, eventTime, estimatedMinutes);
        this.location = (location == null || location.isBlank()) ? "TBA" : location;
    }

    @Override
    public String getCategory() {
        return "Club Event";
    }

    @Override
    public double urgencyScore() {
        if (isCompleted()) return 0.0;

        long minutesLeft = timeUntil().toMinutes();
        if (minutesLeft <= 0) return 9999.0;

        // Events: urgency mostly depends on how soon it starts (time pressure),
        // not on "estimated work".
        double hoursLeft = Math.max(0.5, minutesLeft / 60.0); // allow big urgency if very soon
        double raw = 50.0 / hoursLeft; // soon -> high urgency
        return Math.min(raw, 999.0);
    }

    @Override
    public String display() {
        return super.display()
                + "  Location: " + location + "\n";
    }
}