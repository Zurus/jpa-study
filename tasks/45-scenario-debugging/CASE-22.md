# Кейс 22. Перевод без транзакции: операции «изолированы»

- Тема: @Transactional: атомарность операций (тема 19)
- Difficulty: 2/10
- Сценарий: `ScenarioWalletTransferService.transfer` списывает сумму с
  одного кошелька и зачисляет на другой; после списания выполняется
  контроль — баланс списываемого кошелька не должен уйти в минус,
  иначе перевод отклоняется. Сейчас при отклонении деньги
  «исчезают»: списание фиксируется своей собственной (авто-)транзакцией,
  и последующий отказ контроля его уже не откатывает — а зачисления
  не происходит.
- Что нужно сделать: найди баг
  (`src/main/java/com/example/jpalab/service/ScenarioWalletTransferService.java`)
  и исправь его: перевод должен быть атомарным — либо обе записи,
  либо ни одной. Тест менять нельзя.
- Стартовый код (дефектное состояние,
  `src/main/java/com/example/jpalab/service/ScenarioWalletTransferService.java`):

```java
public void transfer(Long fromId, Long toId, BigDecimal amount) {
    Case22Wallet from = walletRepository.findById(fromId).orElseThrow();
    Case22Wallet to = walletRepository.findById(toId).orElseThrow();

    from.setBalance(from.getBalance().subtract(amount));
    walletRepository.save(from);

    // Контроль после списания: списываемый кошелёк не должен уйти в минус.
    if (from.getBalance().signum() < 0) {
        throw new IllegalStateException("overdraft: transfer rejected");
    }

    to.setBalance(to.getBalance().add(amount));
    walletRepository.save(to);
}
```

- Тест для проверки:

```bash
mvn -Dtest=com.example.jpalab.tasks.t45.CASE22Test#rejectedTransferLeavesBothWalletsUnchanged
```

- Критерий приёмки:
  - тест зелёный;
  - перевод отклонён контролем (`IllegalStateException` «overdraft»);
  - суммарный баланс кошельков не изменился (100.00): ни исчезновение,
    ни появление денег;
  - на получателя ничего не зачислено.
- Подсказка (не решение): `repository.save(...)` вне явной транзакции
  закоммичен сразу (каждая запись — своя изолированная
  (авто-)транзакция) — проверь, в одной ли транзакционной границе
  находятся обе записи и контроль между ними.
