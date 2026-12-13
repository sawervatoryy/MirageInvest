# MirageInvest v0.1

Глобальные серверные инвестиции для Paper 1.21.4 (Java 21).

## Установка
1. Нужны **Vault** + плагин экономики и **PlayerPoints**. PlaceholderAPI — по желанию.
2. Сборка: `mvn clean package`, jar из `target/` положить в `plugins/`.
3. Перед первым запуском на рабочем сервере проверьте `world-border` в `config.yml` (см. ниже).

SQLite JDBC и MySQL Connector скачиваются сервером через `libraries` из plugin.yml.

## Механика
- `/invest` открывает меню. ЛКМ — 1 вложение, Shift+ЛКМ — x5, Shift+ПКМ — x10.
- 1 вложение = +1 к шкале уровня и +1 ОИ. Если денег или уровней не хватает на всю пачку, покупается сколько возможно.
- Уровни общие для сервера и сохраняются до вайпа.

## Выплата в 00:00
Каждый день в 00:00 (`rewards.timezone`) Топ-10 по ОИ делят фонд `rewards.prize-pool`:

    Награда = round(Фонд * ОИ_игрока / Сумма_ОИ_Топ10)

Пример: фонд 2500, ОИ топа в сумме 1000, у игрока 200 → 500 Мификов.
Из-за округления сумма наград может отличаться от фонда на несколько единиц.

- ОИ копятся всю неделю и обнуляются в понедельник в 00:00, после выплаты за воскресенье.
- Если сервер был выключен, при запуске выдаётся одна пропущенная выплата (`catch-up-missed`).
- Дата выплаты сохраняется до начисления: при падении сервера в этот момент выплата может потеряться, но не задвоится. История — таблица `mi_payouts` (`success = 0` — не начислено).

## investments.yml
Добавьте новый раздел в `investments`, его ключ станет id:

```yaml
  experience_extra:
    type: EXPERIENCE      # GUNPOWDER, EXPERIENCE, BORDER
    name: 'Опыт II'
    description: ['&fДополнительный бонус опыта']
    icon: ENCHANTING_TABLE
    slot: 31
    max-level: 20
    cost: 100000
    cost-per-level: 500   # рост цены за уровень
    progress-base: 10     # вложений на уровень
    progress-per-level: 2
    bonus-per-level: 1
    max-bonus: 0
    bonus-suffix: '%'
    level-up-commands: ['say Уровень %level%, бонус %bonus%']
```
Бонусы одного типа складываются.

## Интеграции
Все три улучшения плагин применяет сам. Для других плагинов есть API:

```java
MirageInvestAPI api = Bukkit.getServicesManager().load(MirageInvestAPI.class);
double expBonus = api.getBonus("experience");
```
Событие `InvestmentLevelUpEvent` вызывается при повышении уровня.

## Границы миров
Радиус = `base-radius + уровень * radius-per-level` для каждого мира из `config.yml`.
Плагин выставляет границу при запуске и reload: если ваш мир больше `base-radius`, увеличьте значение
или отключите `world-border.enabled`.

## Команды и права
| Команда | Описание | Право |
|---|---|---|
| `/invest`, `/investments` | меню | `mirageinvest.use` (всем) |
| `/invest reload` | перезагрузка конфигов | `mirageinvest.admin` (op) |
| `/invest setlevel <id> <уровень>` | установить уровень | `mirageinvest.admin` |
| `/invest givepoints <игрок> <ои>` | выдать ОИ | `mirageinvest.admin` |
| `/invest payout` | тест выплаты (**начисляет настоящие Мифики**) | `mirageinvest.admin` |
| `/invest resetweekly` | обнулить ОИ | `mirageinvest.admin` |
| `/invest wipeall confirm` | обнулить уровни (ОИ остаются) | `mirageinvest.admin` |

## Плейсхолдеры
| Плейсхолдер | Значение |
|---|---|
| `%mirageinvest_level_<id>%` | уровень |
| `%mirageinvest_bonus_<id>%` | бонус числом |
| `%mirageinvest_player_points%` | ОИ игрока |
| `%mirageinvest_player_place%` | место (0 — нет) |
| `%mirageinvest_estimated_reward%` | ожидаемая награда |

Id по умолчанию: `gunpowder`, `experience`, `borders`.

## Ограничения
- Настройки хранилища применяются только после перезапуска.
- MySQL используется одним сервером: синхронизации между несколькими серверами нет.
- Данные сохраняются раз в 2 секунды и при выключении.
