package com.example.my_life_game

import android.content.Context
import android.net.Uri
import com.example.my_life_game.data.ExpenseRowEntity
import com.example.my_life_game.data.ExpenseSectionEntity
import com.example.my_life_game.data.GoalEntity
import com.example.my_life_game.data.IncomeRowEntity
import com.example.my_life_game.data.LifeGameDao
import com.example.my_life_game.data.MonthEntity
import com.example.my_life_game.data.PlannerRowEntity
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object ExcelService {
    private val ruMonthMap = mapOf(
        "СЏРЅРІР°СЂ" to 1,
        "С„РµРІСЂР°Р»" to 2,
        "РјР°СЂС‚" to 3,
        "Р°РїСЂРµР»" to 4,
        "РјР°Р№" to 5,
        "РёСЋРЅ" to 6,
        "РёСЋР»" to 7,
        "Р°РІРіСѓСЃС‚" to 8,
        "СЃРµРЅС‚СЏР±СЂ" to 9,
        "РѕРєС‚СЏР±СЂ" to 10,
        "РЅРѕСЏР±СЂ" to 11,
        "РґРµРєР°Р±СЂ" to 12
    )

    suspend fun importFromExcel(context: Context, uri: Uri, dao: LifeGameDao) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            dao.clearMonths()
            dao.clearMainRows()
            dao.clearIncome()
            dao.clearExpenses()
            dao.clearExpenseSections()
            dao.clearDebts()
            dao.clearPlanner()
            dao.clearTasks()
            dao.clearGoals()
            dao.clearQuestions()
            dao.clearIdentityRows()
            dao.clearTraits()

            val workbook = XSSFWorkbook(input)
            var monthOrder = 0

            dao.upsertExpenseSection(ExpenseSectionEntity("РћР±С‹С‡РЅС‹Рµ"))
            dao.upsertExpenseSection(ExpenseSectionEntity("Р Р°Р·РІР»РµС‡РµРЅРёСЏ"))
            dao.upsertExpenseSection(ExpenseSectionEntity("Р’ РЅР°РєРѕРїР»РµРЅРёСЏ"))

            workbook.forEach { sheet ->
                val lower = sheet.sheetName.lowercase(Locale.getDefault())
                val monthId = parseMonthId(lower)
                if (monthId != null) {
                    dao.upsertMonth(MonthEntity(id = monthId, title = sheet.sheetName, orderIndex = monthOrder++))
                }

                if (lower.contains("РґРґСЃ") && monthId != null) {
                    var section = "income"
                    for (row in sheet) {
                        val date = normalizeDate(row.getCell(0)?.asText().orEmpty())
                        val name = row.getCell(1)?.asText().orEmpty().trim()
                        val amount = row.getCell(2)?.asDouble() ?: 0.0
                        val comment = row.getCell(3)?.asText().orEmpty()
                        if (name.contains("СЂР°СЃС…РѕРґ", true)) section = "expense"
                        if (name.contains("РґРѕС…РѕРґ", true)) section = "income"
                        if (name.isBlank() || amount == 0.0) continue

                        if (section == "income") {
                            dao.upsertIncomeRow(
                                IncomeRowEntity(
                                    monthId = monthId,
                                    date = date,
                                    name = name,
                                    amount = amount,
                                    skipInIncome = comment.contains("РЅРµ РІРЅРѕСЃРёС‚СЊ", true)
                                )
                            )
                        } else {
                            val bucket = when {
                                name.contains("СЂР°Р·РІР»РµС‡", true) -> "Р Р°Р·РІР»РµС‡РµРЅРёСЏ"
                                name.contains("РЅР°РєРѕРї", true) -> "Р’ РЅР°РєРѕРїР»РµРЅРёСЏ"
                                else -> "РћР±С‹С‡РЅС‹Рµ"
                            }
                            dao.upsertExpenseSection(ExpenseSectionEntity(bucket))
                            dao.upsertExpenseRow(
                                ExpenseRowEntity(
                                    monthId = monthId,
                                    date = date,
                                    category = name,
                                    amount = amount,
                                    bucket = bucket
                                )
                            )
                        }
                    }
                }

                if (lower.contains("РјРµС‡С‚С‹") || lower.contains("С†РµР»Рё")) {
                    for (row in sheet) {
                        val text = row.getCell(0)?.asText().orEmpty().trim()
                        if (text.length > 3) dao.upsertGoal(GoalEntity(section = "Р–РµР»Р°РЅРёСЏ", text = text))
                    }
                }

                if (lower.contains("РїР»Р°РЅРµСЂ")) {
                    for (row in sheet) {
                        val e = row.getCell(1)?.asDouble() ?: 0.0
                        val c = row.getCell(2)?.asDouble() ?: 0.0
                        val s = row.getCell(3)?.asDouble() ?: 0.0
                        val d = row.getCell(4)?.asDouble() ?: 0.0
                        if (e == 0.0 && c == 0.0 && s == 0.0 && d == 0.0) continue
                        dao.upsertPlannerRow(
                            PlannerRowEntity(
                                date = normalizeDate(row.getCell(0)?.asText().orEmpty()),
                                earned = e,
                                creditPaid = c,
                                saved = s,
                                debtLeft = d
                            )
                        )
                    }
                }
            }
            workbook.close()
        }
    }

    fun exportToExcel(context: Context, uri: Uri, state: UiState) {
        val workbook = XSSFWorkbook()
        val mainSheet = workbook.createSheet("РћСЃРЅРѕРІРЅРѕРµ")
        var i = 0
        state.months.forEach { month ->
            mainSheet.createRow(i++).apply {
                createCell(0).setCellValue(month.title)
                createCell(1).setCellValue(month.incomeFact)
                createCell(2).setCellValue(month.expenseFact)
                createCell(3).setCellValue(month.cashOnHand)
                createCell(4).setCellValue(month.debtLeft)
                createCell(5).setCellValue(month.pushupsFact.toDouble())
            }
        }

        val ddsSheet = workbook.createSheet("РґРґСЃ ${state.currentMonthId}")
        var row = 0
        ddsSheet.createRow(row++).apply {
            createCell(0).setCellValue("Р”Р°С‚Р°")
            createCell(1).setCellValue("РќР°Р·РІР°РЅРёРµ")
            createCell(2).setCellValue("РЎСѓРјРјР°")
            createCell(3).setCellValue("РўРёРї")
        }
        state.incomes.forEach {
            ddsSheet.createRow(row++).apply {
                createCell(0).setCellValue(it.date)
                createCell(1).setCellValue(it.name)
                createCell(2).setCellValue(it.amount)
                createCell(3).setCellValue(if (it.skipInIncome) "РќРµ РІРЅРѕСЃРёС‚СЊ РІ Р·Р°СЂР°Р±РѕС‚РѕРє" else "Р”РѕС…РѕРґ")
            }
        }
        state.expenses.forEach {
            ddsSheet.createRow(row++).apply {
                createCell(0).setCellValue(it.date)
                createCell(1).setCellValue(it.category)
                createCell(2).setCellValue(it.amount)
                createCell(3).setCellValue(it.bucket)
            }
        }

        val debtsSheet = workbook.createSheet("Р”РѕР»РіРё Рё РїР»Р°РЅРµСЂ")
        var d = 0
        state.debts.forEach {
            debtsSheet.createRow(d++).apply {
                createCell(0).setCellValue(it.name)
                createCell(1).setCellValue(it.amount)
            }
        }
        d++
        state.planner.forEach {
            debtsSheet.createRow(d++).apply {
                createCell(0).setCellValue(it.date)
                createCell(1).setCellValue(it.earned)
                createCell(2).setCellValue(it.creditPaid)
                createCell(3).setCellValue(it.saved)
                createCell(4).setCellValue(it.debtLeft)
            }
        }

        context.contentResolver.openOutputStream(uri)?.use { out ->
            workbook.write(out)
            out.flush()
        }
        workbook.close()
    }

    private fun parseMonthId(sheetNameLower: String): String? {
        val year = Regex("(20\\d{2})").find(sheetNameLower)?.value?.toIntOrNull() ?: return null
        val month = ruMonthMap.entries.firstOrNull { sheetNameLower.contains(it.key) }?.value ?: return null
        return YearMonth.of(year, month).toString()
    }

    private fun normalizeDate(raw: String): String {
        if (raw.isBlank()) return LocalDate.now().toString()
        return try {
            LocalDate.parse(raw).toString()
        } catch (_: Exception) {
            try {
                LocalDate.parse(raw, DateTimeFormatter.ofPattern("d.M.yyyy")).toString()
            } catch (_: Exception) {
                LocalDate.now().toString()
            }
        }
    }

    private fun Cell.asText(): String = when (cellType) {
        CellType.STRING -> stringCellValue
        CellType.NUMERIC -> numericCellValue.toString()
        CellType.BOOLEAN -> booleanCellValue.toString()
        else -> ""
    }

    private fun Cell.asDouble(): Double? = when (cellType) {
        CellType.NUMERIC -> numericCellValue
        CellType.STRING -> stringCellValue.replace(',', '.').toDoubleOrNull()
        else -> null
    }
}

