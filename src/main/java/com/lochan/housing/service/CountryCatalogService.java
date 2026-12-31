package com.lochan.housing.service;

import com.lochan.housing.model.CountryConfig;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class CountryCatalogService {

    private static final Map<String, Double> FX_SCALES = Map.ofEntries(
            Map.entry("USD", 1.0), Map.entry("EUR", 0.92), Map.entry("GBP", 0.79),
            Map.entry("CAD", 1.37), Map.entry("AUD", 1.52), Map.entry("NZD", 1.65),
            Map.entry("CHF", 0.88), Map.entry("SGD", 1.34), Map.entry("AED", 3.67),
            Map.entry("SAR", 3.75), Map.entry("QAR", 3.64), Map.entry("KWD", 0.31),
            Map.entry("INR", 84.0), Map.entry("PKR", 278.0), Map.entry("BDT", 120.0),
            Map.entry("LKR", 295.0), Map.entry("NPR", 134.0), Map.entry("CNY", 7.2),
            Map.entry("JPY", 152.0), Map.entry("KRW", 1380.0), Map.entry("VND", 25200.0),
            Map.entry("IDR", 15800.0), Map.entry("THB", 34.0), Map.entry("MYR", 4.4),
            Map.entry("PHP", 58.0), Map.entry("BRL", 5.8), Map.entry("MXN", 20.0),
            Map.entry("ARS", 1020.0), Map.entry("COP", 4350.0), Map.entry("CLP", 970.0),
            Map.entry("PEN", 3.75), Map.entry("NGN", 1650.0), Map.entry("ZAR", 18.0),
            Map.entry("KES", 129.0), Map.entry("EGP", 49.0), Map.entry("TRY", 34.0),
            Map.entry("PLN", 4.0), Map.entry("SEK", 10.7), Map.entry("NOK", 11.0),
            Map.entry("DKK", 6.85), Map.entry("CZK", 23.5), Map.entry("HUF", 380.0),
            Map.entry("RON", 4.6), Map.entry("ILS", 3.7), Map.entry("UAH", 41.0),
            Map.entry("RUB", 96.0), Map.entry("HKD", 7.78), Map.entry("TWD", 32.0)
    );

    private static final Set<String> MILE_COUNTRIES = Set.of("US", "GB", "LR", "MM");

    private final List<CountryConfig> catalog;
    private final Map<String, CountryConfig> byCode;

    public CountryCatalogService() {
        List<CountryConfig> list = new ArrayList<>();
        Map<String, CountryConfig> map = new LinkedHashMap<>();

        for (String iso : Locale.getISOCountries()) {
            Locale loc = new Locale("", iso);
            String name = loc.getDisplayCountry(Locale.ENGLISH);
            if (name == null || name.isBlank()) continue;

            String currencyCode = "USD";
            String symbol = "$";
            try {
                Currency cur = Currency.getInstance(loc);
                if (cur != null) {
                    currencyCode = cur.getCurrencyCode();
                    symbol = cur.getSymbol(loc);
                }
            } catch (Exception ignored) {}

            double scale = FX_SCALES.getOrDefault(currencyCode, 1.0);
            int baseFee = scale >= 500 ? 1000 : (scale >= 50 ? 100 : 10);
            int proMonthly = baseFee * 10;
            String distUnit = MILE_COUNTRIES.contains(iso) ? "mi" : "km";
            String rail = choosePaymentRail(iso, currencyCode);

            CountryConfig cfg = new CountryConfig(
                    iso, name, currencyCode, symbol, scale, distUnit,
                    baseFee, baseFee, proMonthly, rail
            );
            list.add(cfg);
            map.put(iso, cfg);
        }

        list.sort(Comparator.comparing(CountryConfig::name));
        this.catalog = Collections.unmodifiableList(list);
        this.byCode = Collections.unmodifiableMap(map);
    }

    private String choosePaymentRail(String iso, String currency) {
        return switch (iso) {
            case "IN" -> "Razorpay Route / UPI + Stripe Connect";
            case "BR" -> "Stripe Connect / Pix";
            case "NG", "GH", "KE", "ZA" -> "Paystack / Flutterwave + Stripe";
            case "JP" -> "Stripe Connect / Konbini";
            case "US", "CA", "GB", "AU", "NZ", "SG" -> "Stripe Connect (Escrow Hold + Refund)";
            default -> "EUR".equals(currency) ? "Stripe Connect / SEPA" : "Stripe Connect (Global Cards)";
        };
    }

    public List<CountryConfig> getAllCountries() {
        return catalog;
    }

    public Optional<CountryConfig> getByCode(String code) {
        if (code == null) return Optional.empty();
        return Optional.ofNullable(byCode.get(code.toUpperCase(Locale.ROOT)));
    }
}
