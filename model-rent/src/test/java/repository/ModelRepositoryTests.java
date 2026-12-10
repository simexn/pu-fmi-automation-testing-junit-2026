package repository;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.repository.ModelRepository;

import static pu.fmi.modelrent.model.enums.ModelSize.LARGE;
import static pu.fmi.modelrent.model.enums.ModelSize.SMALL;

public class ModelRepositoryTests {
    private final ModelRepository modelRepository = new ModelRepository();

    @Test
    public void testFoundByNameSuccess(){
        AiModel model = modelRepository.findByName("rodopi-large-1");

        Assertions.assertEquals(LARGE, model.getSize() );
    }

    @Test
    public void findFreeBySizeTest(){
        AiModel model = modelRepository.findFreeBySize(SMALL);
        Assertions.assertFalse(model.isBusy());
        Assertions.assertEquals("maritsa-small-1", model.getName());
    }

    @Test
    public void testThatSecondModelIsReturned(){
        AiModel maritsaSmallOne = modelRepository.findByName("maritsa-small-1");
        maritsaSmallOne.setBusy(true);
        AiModel maritsaSmallTwo = modelRepository.findFreeBySize(SMALL);
        Assertions.assertEquals("maritsa-small-2", maritsaSmallTwo.getName());
    }

    //Test 3 from homework
    @Test
    public void testThatNoFreeSmallModelIsReturned(){
        AiModel maritsaSmallOne = modelRepository.findByName("maritsa-small-1");
        AiModel maritsaSmallTwo = modelRepository.findByName("maritsa-small-2");
        maritsaSmallOne.setBusy(true);
        maritsaSmallTwo.setBusy(true);

        AiModel model = modelRepository.findFreeBySize(SMALL);
        Assertions.assertNull(model);
    }
}


