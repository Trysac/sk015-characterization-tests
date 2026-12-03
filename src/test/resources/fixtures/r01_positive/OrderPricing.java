package sample.legacy;

public class OrderPricing {

  public int calculateSubtotal(int quantity, int unitCents) {
    return quantity * unitCents;
  }

  public int applyDiscount(int subtotal, int percent) {
    return subtotal - (subtotal * percent / 100);
  }

  public String formatInvoiceLine(String sku, int totalCents) {
    return sku + ":" + totalCents;
  }
}
