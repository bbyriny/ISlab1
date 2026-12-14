package org.bbyriny.backend.service;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.bbyriny.backend.dto.DragonRequest;
import org.bbyriny.backend.dto.ImportDragon;
import org.bbyriny.backend.entity.*;
import org.bbyriny.backend.exception.ConflictException;

import java.util.List;

@Service
public class ImportWorker {
    private final HelperService helperService;
    private final DragonService dragonService;
    private final Validator validator;

    public ImportWorker(HelperService helperService, DragonService dragonService, Validator validator) {
        this.helperService = helperService;
        this.dragonService = dragonService;
        this.validator = validator;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public int importAll(List<ImportDragon> items) {
        for (int i = 0; i < items.size(); i++) {
            try {
                importOne(items.get(i));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Запись #" + (i + 1) + ": " + e.getMessage());
            } catch (ConflictException e) {
                throw new ConflictException("Запись #" + (i + 1) + ": " + e.getMessage());
            }
        }
        return items.size();
    }

    private void importOne(ImportDragon item) {
        if (item == null) {
            throw new IllegalArgumentException("запись пустая");
        }
        if (item.coordinates() == null) {
            throw new IllegalArgumentException("Координаты обязательны");
        }
        if (item.cave() == null) {
            throw new IllegalArgumentException("Пещера обязательна");
        }

        Coordinates coordinates = new Coordinates();
        coordinates.setX(item.coordinates().x());
        coordinates.setY(item.coordinates().y());
        check(coordinates);
        coordinates = helperService.createCoordinate(coordinates);

        DragonCave cave = new DragonCave();
        cave.setDepth(item.cave().depth());
        check(cave);
        cave = helperService.createCave(cave);

        Long headId = null;
        if (item.head() != null) {
            DragonHead head = new DragonHead();
            head.setSize(item.head().size());
            headId = helperService.createHead(head).getId();
        }

        Long killerId = null;
        if (item.killer() != null) {
            killerId = helperService.createPerson(buildKiller(item.killer())).getId();
        }

        DragonRequest request = new DragonRequest(
                item.name(), coordinates.getId(), cave.getId(), killerId, item.age(), item.description(),
                item.color() == null ? null : item.color().name(),
                item.character() == null ? null : item.character().name(),
                headId);
        check(request);
        dragonService.create(request);
    }

    private Person buildKiller(ImportDragon.Killer data) {
        Person person = new Person();
        person.setName(data.name());
        person.setEyeColor(data.eyeColor());
        person.setHairColor(data.hairColor());
        person.setBirthday(data.birthday());
        person.setWeight(data.weight());
        person.setPassportID(data.passportID());
        if (data.location() != null) {
            Location location = new Location();
            location.setX(data.location().x());
            location.setY(data.location().y());
            location.setZ(data.location().z());
            location.setName(data.location().name());
            check(location);
            person.setLocation(helperService.createLocation(location));
        }
        check(person);
        return person;
    }

    private void check(Object value) {
        for (ConstraintViolation<Object> violation : validator.validate(value)) {
            throw new IllegalArgumentException(violation.getMessage());
        }
    }
}
