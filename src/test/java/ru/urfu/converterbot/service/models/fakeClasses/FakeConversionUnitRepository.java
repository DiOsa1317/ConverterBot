package ru.urfu.converterbot.service.models.fakeClasses;

import ru.urfu.converterbot.domain.models.ConversionUnit;
import ru.urfu.converterbot.domain.repository.ConversionUnitRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FakeConversionUnitRepository implements ConversionUnitRepository {

    private final List<ConversionUnit> units = new ArrayList<>();

    @Override
    public Optional<ConversionUnit> findByCode(String code) {
        return units.stream()
                .filter(unit -> unit.code().equals(code))
                .findFirst();
    }

    @Override
    public List<ConversionUnit> findAll() {
        return new ArrayList<>(units);
    }

    @Override
    public boolean save(ConversionUnit unit) {
        if (findByCode(unit.code()).isPresent()) {
            return false;
        }

        units.add(new ConversionUnit(
                units.size() + 1,
                unit.code(),
                unit.name(),
                unit.category()
        ));
        return true;
    }
}