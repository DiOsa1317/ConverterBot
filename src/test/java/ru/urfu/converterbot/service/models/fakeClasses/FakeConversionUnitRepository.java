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
    public List<String> findAliasesByCode(String code) {
        return findByCode(code)
                .map(ConversionUnit::aliases)
                .orElse(List.of());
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
                unit.chatId(),
                unit.code(),
                unit.name(),
                unit.category(),
                unit.aliases()
        ));
        return true;
    }

    @Override
    public Optional<ConversionUnit> findByCodeAndChatId(String code, long chatId) {
        return units.stream()
                .filter(unit -> unit.code().equals(code) && unit.chatId() != null && unit.chatId().equals(chatId))
                .findFirst();
    }

    @Override
    public List<ConversionUnit> findAllStandard() {
        return units.stream()
                .filter(unit -> unit.chatId() == null)
                .toList();
    }

    @Override
    public List<ConversionUnit> findAllByChatId(long chatId) {
        return units.stream()
                .filter(unit -> unit.chatId() != null && unit.chatId().equals(chatId))
                .toList();
    }

    @Override
    public List<ConversionUnit> findAllAvailableToChat(long chatId) {
        return units.stream()
                .filter(unit -> unit.chatId() == null || unit.chatId().equals(chatId))
                .toList();
    }

    @Override
    public boolean isEmpty() {
        return units.isEmpty();
    }
}
