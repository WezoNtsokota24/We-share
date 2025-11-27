package weshare.controller;

import io.javalin.http.Handler;
import org.javamoney.moneta.Money;
import weshare.model.*;
import weshare.persistence.ExpenseDAO;
import weshare.server.Routes;
import weshare.server.ServiceRegistry;
import weshare.server.WeShareServer;

import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.time.LocalDate;
import java.util.*;

public class ExpensesController {

    public static final Handler view = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);

        Collection<Expense> expenses = expensesDAO.findExpensesForPerson(personLoggedIn);
        Collection<Expense> notFullyPaid = new ArrayList<>();

        MonetaryAmount total = Monetary.getDefaultAmountFactory()
                .setCurrency("ZAR")
                .setNumber(0)
                .create();

        for (Expense expense : expenses) {
            total = total.add(expense.getAmount().subtract(expense.totalAmountForPaymentsReceived()));

            if (!expense.isFullyPaidByOthers()) {
                notFullyPaid.add(expense);
            }
        }

        Map<String, Object> viewModel = new HashMap<>();
        viewModel.put("expenses", notFullyPaid);
        viewModel.put("total", total);
        context.render("expenses.html", viewModel);
    };

//    Needs to be changed accordingly
    public static final Handler newExpenseView = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);

        Collection<Expense> expenses = expensesDAO.findExpensesForPerson(personLoggedIn);
        Map<String, Object> viewModel = Map.of("expenses", expenses);
        context.render("newexpense.html", viewModel);
    };

    public static final Handler addNewExpense = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);
        String description = context.formParamAsClass("description", String.class)
                .check(Objects::nonNull, "Description is required")
                .get();
        int money = context.formParamAsClass("amount", Integer.class)
                .check(Objects::nonNull, "Amount is required")
                .get();
        String dateString = context.formParamAsClass("date", String.class)
                .check(Objects::nonNull, "Date is required")
                .get();
        LocalDate date = LocalDate.parse(dateString, DateHelper.DD_MM_YYYY);

        if (ExpensesController.moneyCheck(money)) {
            Expense expense = new Expense(personLoggedIn, description, MoneyHelper.amountOf(money), date);
            expensesDAO.save(expense);
        }
        context.redirect(Routes.EXPENSES);
    };

    private static boolean moneyCheck(int money) {
        if (money < 1) {
            throw new WeShareException("Expense amount cannot be below 1");
        } else {
            return true;
        }
    }
}
