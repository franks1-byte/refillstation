/**
 * A regular customer of the water refilling station.
 * Tracks the station-owned gallons they are holding (borrowed containers) and any unpaid balance.
 */
public class Customer {
    private final int id;
    private final String name;
    private final String address;
    private int gallonsHeld;      // station gallons currently at the customer's house
    private double balance;       // utang / unpaid amount

    public Customer(int id, String name, String address) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Customer needs a name.");
        this.id = id;
        this.name = name.trim();
        this.address = address == null ? "" : address.trim();
    }

    public void borrowGallons(int n) {
        if (n < 0) throw new IllegalArgumentException("Cannot borrow a negative number of gallons.");
        gallonsHeld += n;
    }

    public void returnGallons(int n) {
        if (n < 0) throw new IllegalArgumentException("Cannot return a negative number of gallons.");
        if (n > gallonsHeld) throw new IllegalArgumentException(name + " only holds " + gallonsHeld + " station gallon(s).");
        gallonsHeld -= n;
    }

    public void charge(double amount) { balance = round(balance + amount); }

    public void pay(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Payment must be more than 0.");
        if (amount > balance + 0.005) throw new IllegalArgumentException("Payment is more than the balance (" + Station.peso(balance) + ").");
        balance = round(balance - amount);
    }

    private static double round(double v) { return Math.round(v * 100) / 100.0; }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public int getGallonsHeld() { return gallonsHeld; }
    public double getBalance() { return balance; }
}
