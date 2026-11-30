package ru.urfu.converterbot.db.repository;

import org.junit.jupiter.api.Test;
import ru.urfu.converterbot.db.DatabaseTestBase;
import ru.urfu.converterbot.domain.models.ConversionUnit;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConversionUnitRepositoryImplTest extends DatabaseTestBase {

    @Test
    void saveAndFindByCode() {
        assertTrue(unitRepository.save(new ConversionUnit(0, "KM", "Километр", "LENGTH")));

        var found = unitRepository.findByCode("KM");
        assertTrue(found.isPresent());
        assertEquals("KM", found.get().code());
    }

    @Test
    void duplicateSaveReturnsFalse() {
        assertTrue(unitRepository.save(new ConversionUnit(0, "KM", "Километр", "LENGTH")));
        assertFalse(unitRepository.save(new ConversionUnit(0, "KM", "Километр", "LENGTH")));
    }

    @Test
    void findAllContainsSavedUnit() {
        unitRepository.save(new ConversionUnit(0, "KM", "Километр", "LENGTH"));

        List<ConversionUnit> all = unitRepository.findAll();
        assertTrue(all.stream().anyMatch(unit -> unit.code().equals("KM")));
    }
}
