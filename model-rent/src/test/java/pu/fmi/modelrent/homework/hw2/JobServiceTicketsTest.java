package pu.fmi.modelrent.homework.hw2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.external.BillingService;
import pu.fmi.modelrent.external.NotificationService;
import pu.fmi.modelrent.external.PaymentDeclinedException;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.JobStatus;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;
import pu.fmi.modelrent.service.JobService;
import pu.fmi.modelrent.service.PriceCalculator;

/**
 * Домашна работа 2: Поддръжката на ModelRent.
 *
 * <p>Всички тестове от домашното се пишат в този клас. Полетата, анотациите, {@code @BeforeEach} и
 * помощните методи ги добавяте вие. Пример за тест към тикет: {@link TicketExampleTest}.
 */
class JobServiceTicketsTest {

  // ==================== Част 1. Тестът, на който никой не вярва ====================

  // 1а. Пуснете теста completeJobTest. Той се изпълнява 50 пъти, всички опити едновременно.
  //     Обяснете защо е бавен и защо понякога пада:
  //     напишете отговора като коментар над вашия тест от 1б.

  // 1б. Вашият тест: бърз и винаги с един и същ резултат.
  /* при моя опит 2/50 теста паднаха след около 1,5 секунди
     това се случи защото charge метода на BillingService изчаква 1,5 секунди и е заложено да има 10% шанс да откаже плащанетоо
     при успешно плащане NotificationService изчаква още 2 секунди, затова успешен опит отнема около 3,5 секунди
   */
    @Test
    void completeJobTest() {
      NotificationService notificationService = mock(NotificationService.class);
      BillingService billingService = mock(BillingService.class);
      JobService jobService =
              new JobService(
                      new ModelRepository(),
                      new PriceCalculator(),
                      notificationService,
                      billingService);
      Client ana = new Client("Ана", Role.STUDENT);
      Job job = jobService.submitJob(ana, "maritsa-small-1", 10_000);
      jobService.startJob(job.getId());

      jobService.completeJob(job.getId());

      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      assertThat(job.getModel().isBusy()).isFalse();
      assertThat(ana.getUsedTokensThisMonth()).isEqualTo(10_000);
      verify(billingService).charge(ana, job.getPrice());
      verify(notificationService).send(ana, "Job #1 completed");
    }

  // ==================== Част 2. Пощенската кутия: основателно или не? ====================

  // Тикет #101: ОСНОВАТЕЛНО - задачата остава RUNNING и модела BUSY, токени не са добавени и имейл не е изпратен
    @Test
    void testPaymentDeclined() {
      NotificationService notificationService = mock(NotificationService.class);
      BillingService billingService = mock(BillingService.class);
      JobService jobService =
              new JobService(
                      new ModelRepository(),
                      new PriceCalculator(),
                      notificationService,
                      billingService);
      Client ana = spy(new Client("Ана", Role.STUDENT));
      Job job = jobService.submitJob(ana, "maritsa-small-1", 10_000);
      jobService.startJob(job.getId());

      doThrow(new PaymentDeclinedException("Card declined"))
              .when(billingService).charge(ana, job.getPrice());

      assertThatThrownBy(() -> jobService.completeJob(job.getId()))
              .isInstanceOf(ModelRentException.class)
              .hasMessage("Payment declined");

      assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
      assertThat(job.getModel().isBusy()).isTrue();
      assertThat(ana.getUsedTokensThisMonth()).isZero();
      verify(ana, never()).addUsedTokens(anyLong());
      verifyNoInteractions(notificationService);
    }

  // Тикет #102: НЕОСНОВАТЕЛНО - задачата струва 0.00 и няма опит за плащане.
    @Test
    void testFreeJobIsNotCharged() {
      NotificationService notificationService = mock(NotificationService.class);
      BillingService billingService = mock(BillingService.class);
      JobService jobService =
              new JobService(
                      new ModelRepository(),
                      new PriceCalculator(),
                      notificationService,
                      billingService);
      Client maria = new Client("Мария", Role.PHD);
      Job job = jobService.submitJob(maria, "maritsa-small-1", 1);
      jobService.startJob(job.getId());

      assertThat(job.getPrice()).isEqualByComparingTo("0.00");

      jobService.completeJob(job.getId());

      verifyNoInteractions(billingService);
      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      verify(notificationService).send(maria, "Job #1 completed");
    }

  // Тикет #103: НЕОСНОВАТЕЛНО - задачата на Георги е приключена и той е таксуван, въпреки че имейлът не е изпратен.
    @Test
    void testCompleteJobWhenEmailFails() {
      NotificationService notificationService = mock(NotificationService.class);
      BillingService billingService = mock(BillingService.class);
      JobService jobService =
              new JobService(
                      new ModelRepository(),
                      new PriceCalculator(),
                      notificationService,
                      billingService);
      Client georgi = new Client("Георги", Role.PARTNER);
      Job job = jobService.submitJob(georgi, "maritsa-small-1", 10_000);
      jobService.startJob(job.getId());

      doThrow(new RuntimeException("Email server is down"))
              .when(notificationService).send(georgi, "Job #1 completed");

      assertThatNoException().isThrownBy(() -> jobService.completeJob(job.getId()));

      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      assertThat(job.getModel().isBusy()).isFalse();
      assertThat(georgi.getUsedTokensThisMonth()).isEqualTo(10_000);
      assertThat(job.getPrice()).isEqualByComparingTo("1.00");
      verify(billingService).charge(georgi, job.getPrice());
      verify(notificationService).send(georgi, "Job #1 completed");
    }

  // Тикет #104: НЕОСНОВАТЕЛНО - само второто плащане е успешно и токените на Ана са отчетени веднъж.
    @Test
    void testCompleteJobAfterPaymentDeclined() {
      NotificationService notificationService = mock(NotificationService.class);
      BillingService billingService = mock(BillingService.class);
      JobService jobService =
              new JobService(
                      new ModelRepository(),
                      new PriceCalculator(),
                      notificationService,
                      billingService);
      Client ana = spy(new Client("Ана", Role.STUDENT));
      Job job = jobService.submitJob(ana, "maritsa-small-1", 10_000);
      jobService.startJob(job.getId());

      doThrow(new PaymentDeclinedException("Card declined"))
              .doNothing()
              .when(billingService).charge(ana, job.getPrice());

      assertThatThrownBy(() -> jobService.completeJob(job.getId()))
              .isInstanceOf(ModelRentException.class)
              .hasMessage("Payment declined");

      assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
      assertThat(job.getModel().isBusy()).isTrue();
      assertThat(ana.getUsedTokensThisMonth()).isZero();
      verify(billingService).charge(ana, job.getPrice());
      verify(ana, never()).addUsedTokens(anyLong());
      verifyNoInteractions(notificationService);

      jobService.completeJob(job.getId());

      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      assertThat(job.getModel().isBusy()).isFalse();
      assertThat(ana.getUsedTokensThisMonth()).isEqualTo(10_000);
      verify(billingService, times(2)).charge(ana, job.getPrice());
      verify(ana).addUsedTokens(10_000);
      verify(notificationService).send(ana, "Job #1 completed");
    }

  // Тикет #105: ОСНОВАТЕЛНО - задачата е безплатна, но изразходва един токен от квотата на Мария.
    @Test
    void testFreeJobUsesOneToken() {
      NotificationService notificationService = mock(NotificationService.class);
      BillingService billingService = mock(BillingService.class);
      JobService jobService =
              new JobService(
                      new ModelRepository(),
                      new PriceCalculator(),
                      notificationService,
                      billingService);
      Client maria = new Client("Мария", Role.PHD);
      Job job = jobService.submitJob(maria, "maritsa-small-1", 1);
      jobService.startJob(job.getId());

      assertThat(job.getPrice()).isEqualByComparingTo("0.00");

      assertThat(maria.getUsedTokensThisMonth()).isZero();

      jobService.completeJob(job.getId());

      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      assertThat(maria.getUsedTokensThisMonth()).isEqualTo(1);
      verifyNoInteractions(billingService);
    }
}
