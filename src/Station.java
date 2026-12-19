import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Business rules for a water refilling station: prices, gallon inventory, sales and the day's log.
 * Kept separate from the menu so it can be tested on its own.
 */
public class Station {
    public enum Product {
        ROUND_5GAL("5-gal round (slim)", 25),
        JUG_5GAL("5-gal jug with faucet", 30),
        GAL_1("1-gallon bottle", 10),
        ALKALINE_5GAL("5-gal alkaline", 45);

        final String label;
        final double price;
        Product(String label, double price) { this.label = label; this.price = price; }
    }

    public record Sale(String customer, Product product, int qty, boolean delivered, boolean borrowedGallon,
                       double amount, boolean paid) { }

    private double deliveryFeePerGallon = 5;      // added per gallon when delivered
    private int gallonsInStock;                   // empty/filled station gallons at the shop
    private final List<Customer> customers = new ArrayList<>();
    private final List<Sale> today = new ArrayList<>();

    public Station(int gallonsInStock) { this.gallonsInStock = gallonsInStock; }

    public Customer addCustomer(String name, String address) {
        Customer c = new Customer(customers.size() + 1, name, address);
        customers.add(c);
        return c;
    }

    /**
     * Sell refills.
     * @param borrow true if the customer takes station gallons (their own containers are not exchanged)
     */
    public Sale sell(Customer c, Product p, int qty, boolean delivered, boolean borrow, boolean paidNow) {
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be at least 1.");
        if (borrow) {
            if (qty > gallonsInStock) throw new IllegalArgumentException("Only " + gallonsInStock + " station gallon(s) left in the shop.");
            gallonsInStock -= qty;
            if (c != null) c.borrowGallons(qty);
        }
        double amount = qty * p.price + (delivered ? qty * deliveryFeePerGallon : 0);
        String who = c == null ? "Walk-in" : c.getName();
        if (!paidNow) {
            if (c == null) throw new IllegalArgumentException("Walk-in customers must pay right away.");
            c.charge(amount);
        }
        Sale s = new Sale(who, p, qty, delivered, borrow, amount, paidNow);
        today.add(s);
        return s;
    }

    public void collectGallons(Customer c, int n) {
        c.returnGallons(n);
        gallonsInStock += n;
    }

    /** Totals for the end-of-day report. */
    public Map<String, Double> dailyTotals() {
        Map<String, Double> m = new LinkedHashMap<>();
        double cash = today.stream().filter(Sale::paid).mapToDouble(Sale::amount).sum();
        double credit = today.stream().filter(s -> !s.paid()).mapToDouble(Sale::amount).sum();
        double delivered = today.stream().filter(Sale::delivered).mapToDouble(Sale::qty).sum();
        double gallons = today.stream().mapToDouble(Sale::qty).sum();
        m.put("Gallons sold", gallons);
        m.put("Delivered gallons", delivered);
        m.put("Cash sales", cash);
        m.put("Credit (utang) sales", credit);
        m.put("Total sales", cash + credit);
        return m;
    }

    public Map<Product, Integer> gallonsByProduct() {
        Map<Product, Integer> m = new LinkedHashMap<>();
        for (Product p : Product.values()) m.put(p, 0);
        today.forEach(s -> m.merge(s.product(), s.qty(), Integer::sum));
        return m;
    }

    public int gallonsOut() { return customers.stream().mapToInt(Customer::getGallonsHeld).sum(); }
    public double totalReceivable() { return customers.stream().mapToDouble(Customer::getBalance).sum(); }

    public static String peso(double v) { return (v < 0 ? "-" : "") + String.format("P%,.2f", Math.abs(v)); }

    public List<Customer> getCustomers() { return customers; }
    public List<Sale> getToday() { return today; }
    public int getGallonsInStock() { return gallonsInStock; }
    public void addStock(int n) { if (n < 0) throw new IllegalArgumentException("Use a positive number."); gallonsInStock += n; }
    public double getDeliveryFeePerGallon() { return deliveryFeePerGallon; }
    public void setDeliveryFeePerGallon(double v) { deliveryFeePerGallon = v; }
    public void closeDay() { today.clear(); }
}
