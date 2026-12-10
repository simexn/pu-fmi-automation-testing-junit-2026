package service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.JobStatus;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;
import pu.fmi.modelrent.service.JobService;
import pu.fmi.modelrent.service.PriceCalculator;

import java.math.BigDecimal;

public class JobServiceTests {
    private final ModelRepository modelRepository = new ModelRepository();
    private final PriceCalculator priceCalculator = new PriceCalculator();
    private final JobService jobService = new JobService(modelRepository, priceCalculator);


    @Test
    void testThatStudentCanCreateJobWith10_000_tokens(){
        Client client = new Client("Tsvetan", Role.STUDENT);
        Job job = jobService.submitJob(client, "maritsa-small-1", 10_000);

        BigDecimal expectedPrice = new BigDecimal("0.50");
        Assertions.assertEquals(JobStatus.QUEUED, job.getStatus());
        Assertions.assertEquals(10_000, job.getTokens());
        Assertions.assertEquals("maritsa-small-1", job.getModel().getName());
        Assertions.assertEquals(expectedPrice, job.getPrice());
    }

    @Test
    void testStudentUnauthorizedForRodopi(){
        Client client = new Client("Tsvetan", Role.STUDENT);
        Assertions.assertThrows(ModelRentException.class, () -> {
            jobService.submitJob(client, "rodopi-large-1", 10_000);
        });
    }

    //Test 4 from homework
    @Test
    void testStudentMonthlyQuotaExceeded(){
        Client client = new Client("Tsvetan", Role.STUDENT);
        client.addUsedTokens(150_000);

        ModelRentException e = Assertions.assertThrows(ModelRentException.class, () -> {
            jobService.submitJob(client, "maritsa-small-1", 60_000);
        });

        Assertions.assertEquals("Monthly quota exceeded", e.getMessage());
    }

    //Test 5 from homework
    @Test
    void testModelIsBusy(){
        Client client = new Client("Tsvetan", Role.STUDENT);
        Job firstJob = jobService.submitJob(client, "maritsa-small-1", 10_000);
        Job secondJob = jobService.submitJob(client, "maritsa-small-1", 10_000);
        jobService.startJob(firstJob.getId());

        ModelRentException e = Assertions.assertThrows(ModelRentException.class, () -> {
            jobService.startJob(secondJob.getId());
        });

        Assertions.assertEquals("Model is busy", e.getMessage());
    }
}
