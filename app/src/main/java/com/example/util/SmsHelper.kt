package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.model.BillCategory
import com.example.model.MonthlyBill
import com.example.model.PaymentRecord
import com.example.model.SmsTemplateType
import com.example.model.Tenant

object SmsHelper {

    fun buildPaymentConfirmationSms(
        houseName: String,
        payment: PaymentRecord
    ): String {
        val monthLabel = DateFormats.formatMonthLabel(payment.billingMonth)
        return "[$houseName] প্রিয় ${payment.tenantName} (ইউনিট ${payment.unitNumber}), " +
            "$monthLabel মাসের ${payment.categoryEnum.labelBn} বাবদ ${MoneyFormat.taka(payment.amount)} " +
            "(${payment.methodEnum.labelBn}) পরিশোধ হয়েছে। রসিদ নং: ${payment.receiptNumber}। ধন্যবাদ।"
    }

    fun buildDueReminderSms(
        houseName: String,
        tenantName: String,
        unitNumber: String,
        totalDue: Double,
        monthLabel: String
    ): String {
        return "[$houseName] প্রিয় $tenantName (ইউনিট $unitNumber), " +
            "$monthLabel পর্যন্ত আপনার মোট বকেয়া ${MoneyFormat.taka(totalDue)}। " +
            "অনুগ্রহ করে দ্রুত পরিশোধ করুন। ধন্যবাদ।"
    }

    fun buildMonthlyRentReminderSms(
        houseName: String,
        tenant: Tenant,
        billingMonth: String
    ): String {
        val monthLabel = DateFormats.formatMonthLabel(billingMonth)
        return "[$houseName] প্রিয় ${tenant.name} (ইউনিট ${tenant.unitNumber}), " +
            "$monthLabel মাসের বাড়ি ভাড়া ${MoneyFormat.taka(tenant.monthlyRent)} নির্ধারিত সময়ের মধ্যে " +
            "পরিশোধ করার অনুরোধ রইল। ধন্যবাদ।"
    }

    fun buildUtilityBillReminderSms(
        houseName: String,
        bill: MonthlyBill
    ): String {
        val monthLabel = DateFormats.formatMonthLabel(bill.billingMonth)
        val meterPart = if (bill.categoryEnum == BillCategory.ELECTRICITY && bill.currMeterReading > 0) {
            " (মিটার: ${MoneyFormat.plainNumber(bill.prevMeterReading)}->${MoneyFormat.plainNumber(bill.currMeterReading)}, ইউনিট: ${MoneyFormat.plainNumber(bill.consumedUnits)})"
        } else ""
        return "[$houseName] প্রিয় ${bill.tenantName} (ইউনিট ${bill.unitNumber}), " +
            "$monthLabel মাসের ${bill.categoryEnum.labelBn}$meterPart বাবদ বকেয়া ${MoneyFormat.taka(bill.remainingDue)} " +
            "(শেষ তারিখ: ${bill.dueDate})। অনুগ্রহ করে পরিশোধ করুন।"
    }

    fun launchSimSmsComposer(
        context: Context,
        phone: String,
        message: String
    ): Boolean {
        val cleanPhone = phone.trim().replace(" ", "")
        if (cleanPhone.isBlank()) {
            Toast.makeText(context, "সঠিক মোবাইল নম্বর পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(cleanPhone)}")
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.fromParts("sms", cleanPhone, null)).apply {
                    putExtra("sms_body", message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                Toast.makeText(context, "SMS অ্যাপ চালু করা যায়নি", Toast.LENGTH_SHORT).show()
                false
            }
        }
    }

    fun templateTitle(type: SmsTemplateType): String = type.labelBn
}
