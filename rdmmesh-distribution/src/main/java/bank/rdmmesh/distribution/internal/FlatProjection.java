package bank.rdmmesh.distribution.internal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import bank.rdmmesh.distribution.internal.service.DistributionService.ExportResult;
import bank.rdmmesh.distribution.internal.service.DistributionService.ItemDto;

/**
 * Чистая проекция справочника в «плоскую» табличную форму для ETL/dbt: одна колонка на
 * каждую key-part и на каждый атрибут под их именами из схемы справочника, плюс
 * {@code label}/{@code description} (отображаемое имя/описание элемента, язык уже выбран) и
 * {@code effective_from}/{@code effective_to}. Имена универсальны (берутся из самого
 * справочника — {@code key_spec.parts[].name} и {@code propertyOrder}), а не хардкодятся
 * под конкретный downstream. Используется CSV- и JSON-выгрузкой {@code /export?format=*-flat}.
 *
 * <p>Порядок колонок: ключи → {@code label} → {@code description} → атрибуты →
 * {@code effective_from} → {@code effective_to}.
 */
public final class FlatProjection {

    private FlatProjection() {}

    /** Имена колонок: ключи (или единый {@code key}) + label/description + атрибуты + даты. */
    public static List<String> columns(ExportResult r) {
        List<String> cols = new ArrayList<>();
        if (r.keyOrder() == null || r.keyOrder().isEmpty()) {
            cols.add("key");
        } else {
            cols.addAll(r.keyOrder());
        }
        cols.add("label");
        cols.add("description");
        if (r.attributeOrder() != null) cols.addAll(r.attributeOrder());
        cols.add("effective_from");
        cols.add("effective_to");
        return cols;
    }

    /** Строка как упорядоченная карта колонка→значение (порядок совпадает с {@link #columns}). */
    public static Map<String, Object> row(ItemDto i, ExportResult r) {
        Map<String, Object> row = new LinkedHashMap<>();
        List<String> keyOrder = r.keyOrder();
        if (keyOrder == null || keyOrder.isEmpty()) {
            row.put("key", String.join(".", i.keyParts()));
        } else {
            for (int k = 0; k < keyOrder.size(); k++) {
                row.put(keyOrder.get(k), k < i.keyParts().size() ? i.keyParts().get(k) : null);
            }
        }
        row.put("label", i.label());
        row.put("description", i.description());
        if (r.attributeOrder() != null) {
            for (String attr : r.attributeOrder()) {
                row.put(attr, i.attributes() == null ? null : i.attributes().get(attr));
            }
        }
        row.put("effective_from", i.effectiveFrom());
        row.put("effective_to", i.effectiveTo());
        return row;
    }
}
