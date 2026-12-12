package com.sortly.app.core

enum class ReminderGroup { BILLS, TRAVEL, DELIVERIES }

enum class ReminderKind(val group: ReminderGroup) {
    BILL(ReminderGroup.BILLS),
    RECHARGE(ReminderGroup.BILLS),
    DELIVERY(ReminderGroup.DELIVERIES),
    TRAIN(ReminderGroup.TRAVEL),
    FLIGHT(ReminderGroup.TRAVEL),
}
