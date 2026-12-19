# Refill Station Manager (Java)

A console app for running a water refilling station day to day. It records walk-in and delivery sales, tracks the station's gallons that customers borrow, keeps customer balances (utang), and makes an end-of-day report.

**Type:** Business · Java 17+

## Features
- Products: 5-gal round (slim), 5-gal jug with faucet, 1-gallon, 5-gal alkaline (sample prices)
- **Walk-in sales:** customers pay right away
- **Customer sales:** delivered (+₱5 per gallon), paid now or added to **utang**
- **Station gallon tracking:** how many are in the shop and how many each customer is holding. When gallons are collected, the app won't accept more than the customer actually has
- **Payments:** rejects paying more than the balance
- **Delivery list** with checkboxes and how much to collect at each stop
- **End-of-day report:** gallons per product, cash vs. credit sales, gallons in the shop and outside, and total receivable. Saved to `report-YYYY-MM-DD.txt`

## Run it
**IntelliJ:** open the folder, mark `src` as Sources Root, run `RefillStation.main()`.

**Terminal:**
```bash
javac -d out src/*.java
java -cp out RefillStation
```

## Files
- `Customer.java`: customer, borrowed gallons, balance
- `Station.java`: products, prices, sales rules, daily totals
- `RefillStation.java`: menu, reports and input checks

---
Made by John Francis. Station name, customers and prices are samples.
