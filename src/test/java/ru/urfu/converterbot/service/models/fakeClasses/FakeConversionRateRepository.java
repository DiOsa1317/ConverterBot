package ru.urfu.converterbot.service.models.fakeClasses;

import ru.urfu.converterbot.domain.models.ConversionRate;
import ru.urfu.converterbot.domain.repository.ConversionRateRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FakeConversionRateRepository implements ConversionRateRepository {

    private final List<ConversionRate> rates = new ArrayList<>();

    @Override
    public Optional<ConversionRate> findByCodes(String fromCode, String toCode) {
        return rates.stream()
                .filter(rate -> rate.fromCode().equals(fromCode))
                .filter(rate -> rate.toCode().equals(toCode))
                .findFirst();
    }

    @Override
    public List<ConversionRate> findAll() {
        return new ArrayList<>(rates);
    }

    @Override
    public boolean saveOrUpdate(ConversionRate rate) {
        rates.removeIf(existing ->
                existing.fromCode().equals(rate.fromCode())
                        && existing.toCode().equals(rate.toCode()));

        rates.add(rate);
        return true;
    }

    @Override
    public boolean saveAll(List<ConversionRate> newRates) {
        for (ConversionRate rate : newRates) {
            saveOrUpdate(rate);
        }
        return true;
    }
}