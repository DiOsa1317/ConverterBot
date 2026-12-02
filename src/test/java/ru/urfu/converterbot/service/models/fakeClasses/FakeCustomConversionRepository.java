package ru.urfu.converterbot.service.models.fakeClasses;

import ru.urfu.converterbot.domain.models.CustomConversion;
import ru.urfu.converterbot.domain.repository.CustomConversionRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Заглушка {@link CustomConversionRepository} для тестов.
 * Все методы бесполезны (no-op), не хранят ничего в БД.
 */
public class FakeCustomConversionRepository implements CustomConversionRepository {
    private final List<CustomConversion> conversions = new ArrayList<>();

    @Override
    public boolean save(CustomConversion conversion) {
        conversions.removeIf(existing ->
                existing.chatId() == conversion.chatId()
                        && existing.fromUnitId() == conversion.fromUnitId()
                        && existing.toUnitId() == conversion.toUnitId()
        );

        conversions.add(conversion);
        return true;
    }

    @Override
    public Optional<CustomConversion> findByChatIdFromAndAndTo(
            long chatId, long from, long to
    ) {
        return conversions.stream()
                .filter(conversion -> conversion.chatId() == chatId)
                .filter(conversion -> conversion.fromUnitId() == from)
                .filter(conversion -> conversion.toUnitId() == to)
                .findFirst();
    }

    @Override
    public List<CustomConversion> findAllOutgoing(long chatId) {
        return conversions.stream()
                .filter(conversion -> conversion.chatId() == chatId)
                .toList();
    }

    @Override
    public boolean deleteByChatIdAndFromAndTo(
            long chatId, long from, long to
    ) {
        return conversions.removeIf(conversion ->
                conversion.chatId() == chatId
                        && conversion.fromUnitId() == from
                        && conversion.toUnitId() == to
        );
    }

    @Override
    public boolean updateCustomConversion(
            long chatId, long from, long to, BigDecimal rate
    ) {
        for (int i = 0; i < conversions.size(); i++) {
            var c = conversions.get(i);
            if (c.chatId() == chatId && c.fromUnitId() == from && c.toUnitId() == to) {
                conversions.set(i, new CustomConversion(from, to, rate, chatId));
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> findAllUnitNames(long chatId) {
        List<String> unitNames = new ArrayList<>();

        for (CustomConversion conversion : conversions) {
            if (conversion.chatId() == chatId) {
                // We don't have unit names stored in CustomConversion, just IDs
                // Return the IDs as strings for compatibility
                String fromId = String.valueOf(conversion.fromUnitId());
                String toId = String.valueOf(conversion.toUnitId());
                if (!unitNames.contains(fromId)) {
                    unitNames.add(fromId);
                }
                if (!unitNames.contains(toId)) {
                    unitNames.add(toId);
                }
            }
        }

        return unitNames;
    }
}
