package bank.rdmmesh.distribution.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import bank.rdmmesh.distribution.internal.service.DistributionService.ExportResult;
import bank.rdmmesh.distribution.internal.service.DistributionService.ItemDto;

/**
 * Pure-тесты плоской проекции справочника (колонки = ключи + атрибуты + даты эффективности).
 * Проверяем порядок колонок, маппинг key-part'ов по позициям и атрибутов по имени.
 */
class FlatProjectionTest {

    private static ItemDto item(List<String> keyParts, Map<String, Object> attrs, String from, String to) {
        return new ItemDto(keyParts, null, "лейбл", "описание", attrs, 0, "ACTIVE", from, to);
    }

    private static ExportResult export(
            List<String> keyOrder, List<String> attrOrder, List<ItemDto> items) {
        return new ExportResult("ecl", "r_ecl_branch_sgmnt", "1.0.0", "hash", items, keyOrder, attrOrder);
    }

    @Test
    void columns_are_keys_then_label_desc_then_attributes_then_effective_dates() {
        ExportResult r = export(List.of("code"), List.of("load_dttm"), List.of());
        assertThat(FlatProjection.columns(r))
                .containsExactly("code", "label", "description", "load_dttm", "effective_from", "effective_to");
    }

    @Test
    void row_maps_keys_by_position_label_and_attributes_by_name() {
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("load_dttm", "2026-06-08");
        ItemDto i = item(List.of("1"), attrs, "2020-01-01", "9999-12-31");
        ExportResult r = export(List.of("code"), List.of("load_dttm"), List.of(i));

        Map<String, Object> row = FlatProjection.row(i, r);
        assertThat(row).containsExactlyEntriesOf(orderedRow(
                "code", "1",
                "label", "лейбл",
                "description", "описание",
                "load_dttm", "2026-06-08",
                "effective_from", "2020-01-01",
                "effective_to", "9999-12-31"));
    }

    @Test
    void composite_key_is_split_into_named_columns() {
        ItemDto i = item(List.of("11", "2"), Map.of("branch_code", "11"), null, null);
        ExportResult r = export(List.of("code", "branch_sgmnt_id"), List.of("branch_code"), List.of(i));

        Map<String, Object> row = FlatProjection.row(i, r);
        assertThat(row.keySet())
                .containsExactly("code", "branch_sgmnt_id", "label", "description",
                        "branch_code", "effective_from", "effective_to");
        assertThat(row).containsEntry("code", "11").containsEntry("branch_sgmnt_id", "2");
    }

    @Test
    void missing_key_names_fall_back_to_single_key_column() {
        ItemDto i = item(List.of("11", "2"), Map.of(), null, null);
        ExportResult r = export(List.of(), List.of(), List.of(i));

        assertThat(FlatProjection.columns(r))
                .containsExactly("key", "label", "description", "effective_from", "effective_to");
        assertThat(FlatProjection.row(i, r)).containsEntry("key", "11.2");
    }

    @Test
    void absent_attribute_value_is_null_not_omitted() {
        ItemDto i = item(List.of("1"), Map.of(), null, null);
        ExportResult r = export(List.of("code"), List.of("load_dttm"), List.of(i));

        Map<String, Object> row = FlatProjection.row(i, r);
        assertThat(row).containsKey("load_dttm");
        assertThat(row.get("load_dttm")).isNull();
    }

    private static Map<String, Object> orderedRow(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
