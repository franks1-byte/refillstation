import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Refill Station Manager - day-to-day app for a water refilling station:
 * walk-in and delivery sales, borrowed station gallons, customer balances (utang)
 * and an end-of-day report.
 *
 * Author: John Francis
 */
public class RefillStation {
    private final Station st = new Station(40);
    private final Scanner in = new Scanner(System.in);

    public static void main(String[] args) {
        new RefillStation().run();
    }

    private void run() {
        loadSample();
        System.out.println("==========================================");
        System.out.println("   AGUA FRESCA REFILLING STATION (sample)");
        System.out.println("==========================================");
        while (true) {
            System.out.printf("%nStation gallons in shop: %d | out with customers: %d | receivable: %s%n",
                    st.getGallonsInStock(), st.gallonsOut(), Station.peso(st.totalReceivable()));
            System.out.println("[1] Walk-in sale        [2] Customer / delivery sale");
            System.out.println("[3] Collect empty gallons [4] Receive payment");
            System.out.println("[5] Customers list      [6] Today's sales");
            System.out.println("[7] Delivery list       [8] End of day report");
            System.out.println("[9] Add new customer    [0] Exit");
            switch (readInt("Choose: ", 0, 9)) {
                case 1 -> walkIn();
                case 2 -> customerSale();
                case 3 -> collect();
                case 4 -> payment();
                case 5 -> listCustomers();
                case 6 -> todaySales();
                case 7 -> deliveryList();
                case 8 -> endOfDay();
                case 9 -> addCustomer();
                case 0 -> { System.out.println("Salamat! Daghang suki ugma."); return; }
                default -> { }
            }
        }
    }

    private void walkIn() {
        Station.Product p = pickProduct();
        int qty = readInt("How many? ", 1, 100);
        boolean borrow = readYesNo("Using station gallons (customer has no container)? (y/n): ");
        try {
            Station.Sale s = st.sell(null, p, qty, false, borrow, true);
            System.out.printf("Collect %s. %s%n", Station.peso(s.amount()),
                    borrow ? "Note: walk-in took " + qty + " station gallon(s) - ask for a deposit or ID." : "");
        } catch (IllegalArgumentException e) {
            System.out.println("Not saved: " + e.getMessage());
        }
    }

    private void customerSale() {
        Customer c = pickCustomer();
        if (c == null) return;
        Station.Product p = pickProduct();
        int qty = readInt("How many? ", 1, 100);
        boolean delivered = readYesNo("Deliver? (+" + Station.peso(st.getDeliveryFeePerGallon()) + "/gallon) (y/n): ");
        boolean borrow = readYesNo("Give station gallons (customer keeps them until next refill)? (y/n): ");
        boolean paid = readYesNo("Paid now? (n = add to utang) (y/n): ");
        try {
            Station.Sale s = st.sell(c, p, qty, delivered, borrow, paid);
            System.out.printf("%s: %d x %s = %s %s%n", c.getName(), qty, p.label, Station.peso(s.amount()),
                    paid ? "(paid)" : "(added to balance, now " + Station.peso(c.getBalance()) + ")");
        } catch (IllegalArgumentException e) {
            System.out.println("Not saved: " + e.getMessage());
        }
    }

    private void collect() {
        Customer c = pickCustomer();
        if (c == null) return;
        if (c.getGallonsHeld() == 0) { System.out.println(c.getName() + " has no station gallons."); return; }
        int n = readInt("Gallons returned (holding " + c.getGallonsHeld() + "): ", 1, c.getGallonsHeld());
        st.collectGallons(c, n);
        System.out.println("Collected. " + c.getName() + " now holds " + c.getGallonsHeld() + ".");
    }

    private void payment() {
        Customer c = pickCustomer();
        if (c == null) return;
        if (c.getBalance() == 0) { System.out.println("No balance."); return; }
        double amt = readDouble("Amount (balance " + Station.peso(c.getBalance()) + "): ");
        try {
            c.pay(amt);
            System.out.println("Paid. New balance " + Station.peso(c.getBalance()));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    private void listCustomers() {
        String f = "%-3s %-22s %-28s %8s %12s%n";
        System.out.printf(f, "#", "Name", "Address", "Gallons", "Balance");
        System.out.println("-".repeat(78));
        for (Customer c : st.getCustomers()) {
            System.out.printf(f, c.getId(), cut(c.getName(), 22), cut(c.getAddress(), 28), c.getGallonsHeld(), Station.peso(c.getBalance()));
        }
    }

    private void todaySales() {
        List<Station.Sale> sales = st.getToday();
        if (sales.isEmpty()) { System.out.println("No sales yet today."); return; }
        String f = "%-18s %-22s %4s %-9s %11s %s%n";
        System.out.printf(f, "Customer", "Product", "Qty", "Type", "Amount", "");
        for (Station.Sale s : sales) {
            System.out.printf(f, cut(s.customer(), 18), cut(s.product().label, 22), s.qty(),
                    s.delivered() ? "Delivery" : "Pickup", Station.peso(s.amount()), s.paid() ? "" : "UTANG");
        }
    }

    private void deliveryList() {
        List<Station.Sale> d = st.getToday().stream().filter(Station.Sale::delivered).toList();
        if (d.isEmpty()) { System.out.println("No deliveries yet."); return; }
        System.out.println("DELIVERY LIST - " + LocalDate.now());
        for (Station.Sale s : d) {
            String addr = st.getCustomers().stream().filter(c -> c.getName().equals(s.customer()))
                    .map(Customer::getAddress).findFirst().orElse("");
            System.out.printf("[ ] %-18s %-28s %2d x %-20s %s%n", cut(s.customer(), 18), cut(addr, 28), s.qty(),
                    cut(s.product().label, 20), s.paid() ? "PAID" : "collect " + Station.peso(s.amount()));
        }
    }

    private void endOfDay() {
        Map<String, Double> t = st.dailyTotals();
        StringBuilder sb = new StringBuilder();
        sb.append("END OF DAY REPORT - ").append(LocalDate.now()).append("\n").append("-".repeat(40)).append("\n");
        st.gallonsByProduct().forEach((p, q) -> { if (q > 0) sb.append(String.format("  %-26s %5d%n", p.label, q)); });
        sb.append("-".repeat(40)).append("\n");
        t.forEach((k, v) -> sb.append(k.contains("allons") ? String.format("%-26s %13.0f%n", k, v)
                : String.format("%-26s %13s%n", k, Station.peso(v))));
        sb.append(String.format("%-26s %13d%n", "Station gallons in shop", st.getGallonsInStock()));
        sb.append(String.format("%-26s %13d%n", "Station gallons outside", st.gallonsOut()));
        sb.append(String.format("%-26s %13s%n", "Total receivable (utang)", Station.peso(st.totalReceivable())));
        System.out.print(sb);
        if (readYesNo("Save report and start a new day? (y/n): ")) {
            Path file = Path.of("report-" + LocalDate.now() + ".txt");
            try {
                Files.writeString(file, sb.toString());
                System.out.println("Saved " + file);
            } catch (IOException e) {
                System.out.println("Could not save: " + e.getMessage());
            }
            st.closeDay();
        }
    }

    private void addCustomer() {
        Customer c = st.addCustomer(readLine("Name: "), readLine("Address / landmark: "));
        System.out.println("Added customer #" + c.getId());
    }

    private void loadSample() {
        Customer a = st.addCustomer("Aling Rosa", "Purok 2, near basketball court");
        Customer b = st.addCustomer("Mabini Boarding House", "Yellow 3-storey, Lapasan");
        Customer c = st.addCustomer("Kuya Jonjon Carinderia", "Highway, beside vulcanizing");
        st.sell(a, Station.Product.ROUND_5GAL, 2, true, true, true);
        st.sell(b, Station.Product.JUG_5GAL, 6, true, true, false);
        st.sell(c, Station.Product.ROUND_5GAL, 4, false, false, false);
        st.sell(null, Station.Product.GAL_1, 3, false, false, true);
    }

    // ---------- helpers ----------
    private Station.Product pickProduct() {
        Station.Product[] ps = Station.Product.values();
        for (int i = 0; i < ps.length; i++) System.out.printf("[%d] %-24s %s%n", i + 1, ps[i].label, Station.peso(ps[i].price));
        return ps[readInt("Product: ", 1, ps.length) - 1];
    }

    private Customer pickCustomer() {
        List<Customer> cs = st.getCustomers();
        if (cs.isEmpty()) { System.out.println("No customers yet. Use option 9."); return null; }
        for (Customer c : cs) System.out.printf("[%d] %s%n", c.getId(), c.getName());
        return cs.get(readInt("Customer #: ", 1, cs.size()) - 1);
    }

    private String readLine(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!in.hasNextLine()) System.exit(0);
            String s = in.nextLine().trim();
            if (!s.isEmpty()) return s;
        }
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                int v = Integer.parseInt(readLine(prompt));
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) { }
            System.out.println("Enter a number from " + min + " to " + max + ".");
        }
    }

    private double readDouble(String prompt) {
        while (true) {
            try {
                double v = Double.parseDouble(readLine(prompt).replace(",", ""));
                if (v > 0) return v;
            } catch (NumberFormatException ignored) { }
            System.out.println("Enter a number more than 0.");
        }
    }

    private boolean readYesNo(String prompt) { return readLine(prompt).toLowerCase().startsWith("y"); }
    private static String cut(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 3) + "..."; }
}
