package in.pishon.shop.notify;

import in.pishon.shop.domain.BusinessSettings;
import in.pishon.shop.domain.ShopOrder;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Plain inline-styled HTML. No external CSS or images, because mail clients
 * strip stylesheets and block remote images by default.
 */
public final class EmailTemplates {

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a").withZone(ZoneId.of("Asia/Kolkata"));

    private EmailTemplates() {
    }

    public static String ownerNewOrder(ShopOrder o) {
        String items = o.getItems().stream()
                .map(i -> row(i.getQuantity() + " x " + esc(i.getProductName())
                        + " (" + i.getPackSizeMl() + " ml)", rupees(i.getLineTotalPaise())))
                .reduce("", String::concat);

        return wrap("New order " + esc(o.getOrderRef()), """
                <p style="margin:0 0 16px">A new order has come in.</p>
                <table style="width:100%%;border-collapse:collapse;font-size:14px">
                  %s
                  %s
                  %s
                </table>
                <h3 style="font-size:14px;margin:22px 0 6px">Deliver to</h3>
                <p style="margin:0;font-size:14px;line-height:1.6;white-space:pre-line">%s</p>
                <p style="margin:10px 0 0;font-size:14px">Mobile: <strong>%s</strong></p>
                <p style="margin:22px 0 0;font-size:13px;color:#6B736F">
                  Placed %s &middot; %s / %s
                </p>
                """.formatted(items,
                row("Delivery", rupees(o.getShippingPaise())),
                rowStrong("Total", rupees(o.getTotalPaise())),
                esc(o.getAddress().asLabelBlock()),
                esc(o.getAddress().getMobile()),
                STAMP.format(o.getPlacedAt()),
                o.getPaymentMethod(), o.getPaymentStatus()));
    }

    public static String ownerUpiToVerify(ShopOrder o, String utr) {
        return wrap("UPI payment to verify - " + esc(o.getOrderRef()), """
                <p style="margin:0 0 14px">A customer says they have paid by UPI.</p>
                <p style="margin:0 0 14px;font-size:14px">
                  Order <strong>%s</strong> &middot; <strong>%s</strong><br>
                  Reference given: <strong>%s</strong>
                </p>
                <p style="margin:0;padding:12px 14px;background:#FBF3DE;border-left:4px solid #B8974A;
                          font-size:13px;line-height:1.6">
                  Check this against your bank statement before dispatching.
                  A reference number on its own is not proof that money arrived.
                </p>
                """.formatted(esc(o.getOrderRef()), rupees(o.getTotalPaise()), esc(utr)));
    }

    public static String customerOrderPlaced(ShopOrder o, BusinessSettings s, String trackUrl) {
        return wrap("Your order is confirmed", """
                <p style="margin:0 0 16px">Thank you for your order.</p>
                <p style="margin:0 0 16px;font-size:14px">
                  Order <strong>%s</strong> &middot; <strong>%s</strong>
                </p>
                <p style="margin:0 0 20px;font-size:14px">
                  We will send another note when your parcel is on its way.
                </p>
                <p style="margin:0 0 22px">
                  <a href="%s" style="background:#14432B;color:#fff;text-decoration:none;
                     padding:11px 20px;border-radius:8px;font-size:14px;display:inline-block">
                     Track your order</a>
                </p>
                <p style="margin:0;font-size:12px;color:#6B736F">
                  Keep this link private &mdash; anyone who has it can see your order status.
                </p>
                """.formatted(esc(o.getOrderRef()), rupees(o.getTotalPaise()), esc(trackUrl)));
    }

    public static String customerShipped(ShopOrder o, String courier, String awb, String trackUrl) {
        String courierLine = courier == null || courier.isBlank()
                ? ""
                : "<p style=\"margin:0 0 16px;font-size:14px\">Courier: <strong>" + esc(courier)
                  + "</strong>" + (awb == null || awb.isBlank() ? ""
                        : "<br>Tracking number: <strong>" + esc(awb) + "</strong>") + "</p>";

        return wrap("Your parcel is on its way", """
                <p style="margin:0 0 16px">Your order <strong>%s</strong> has been dispatched.</p>
                %s
                <p style="margin:0 0 22px">
                  <a href="%s" style="background:#14432B;color:#fff;text-decoration:none;
                     padding:11px 20px;border-radius:8px;font-size:14px;display:inline-block">
                     Track your order</a>
                </p>
                """.formatted(esc(o.getOrderRef()), courierLine, esc(trackUrl)));
    }

    public static String customerDelivered(ShopOrder o) {
        return wrap("Your order has been delivered", """
                <p style="margin:0 0 16px">Order <strong>%s</strong> has been delivered.</p>
                <p style="margin:0 0 16px;font-size:14px">
                  We hope you are happy with it. If anything is wrong, reply to this
                  email and we will help.
                </p>
                <p style="margin:0;font-size:13px;color:#6B736F">For external use only.</p>
                """.formatted(esc(o.getOrderRef())));
    }

    public static String customerCancelled(ShopOrder o, String reason) {
        String why = reason == null || reason.isBlank() ? ""
                : "<p style=\"margin:0 0 16px;font-size:14px\">Reason: " + esc(reason) + "</p>";

        return wrap("Your order has been cancelled", """
                <p style="margin:0 0 16px">Order <strong>%s</strong> has been cancelled.</p>
                %s
                <p style="margin:0;font-size:14px">
                  If you have already paid, any refund will follow our refund policy.
                  Reply to this email if you have a question.
                </p>
                """.formatted(esc(o.getOrderRef()), why));
    }

    // ------------------------------------------------------------------

    private static String wrap(String heading, String inner) {
        return """
                <div style="font-family:Arial,Helvetica,sans-serif;background:#F1F5EB;padding:26px">
                  <div style="max-width:560px;margin:0 auto;background:#fff;border-radius:12px;
                              padding:28px;color:#1A211D">
                    <h2 style="margin:0 0 18px;font-size:19px;color:#0F3D28">%s</h2>
                    %s
                  </div>
                </div>
                """.formatted(heading, inner);
    }

    private static String row(String label, String value) {
        return """
                <tr><td style="padding:5px 0;border-bottom:1px solid #EDEDED">%s</td>
                <td style="padding:5px 0;border-bottom:1px solid #EDEDED;text-align:right">%s</td></tr>
                """.formatted(label, value);
    }

    private static String rowStrong(String label, String value) {
        return """
                <tr><td style="padding:9px 0;font-weight:bold">%s</td>
                <td style="padding:9px 0;text-align:right;font-weight:bold">%s</td></tr>
                """.formatted(label, value);
    }

    private static String rupees(long paise) {
        return "Rs " + BigDecimal.valueOf(paise).movePointLeft(2).toPlainString();
    }

    /** Customer-supplied text goes into HTML, so it must be escaped. */
    private static String esc(String v) {
        if (v == null) {
            return "";
        }
        return v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
