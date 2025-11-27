package weshare.controller;

import io.javalin.http.Handler;
import weshare.model.*;
import weshare.persistence.ExpenseDAO;
import weshare.server.Routes;
import weshare.server.ServiceRegistry;
import weshare.server.WeShareServer;

import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.time.LocalDate;
import java.util.*;

public class PaymentController {

    public static final Handler requestSent = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);

        Collection<PaymentRequest> requestsSent = expensesDAO.findPaymentRequestsSent(personLoggedIn);
        Collection<PaymentRequest> unpaidRequests = new ArrayList<>();
        MonetaryAmount total = Monetary.getDefaultAmountFactory()
                .setCurrency("ZAR")
                .setNumber(0)
                .create();

        for (PaymentRequest expense : requestsSent) {
            if (!expense.isPaid()) {
                unpaidRequests.add(expense);
                total = total.add(expense.getAmountToPay());
            }
        }

        Map<String, Object> viewModel = new HashMap<>();
        viewModel.put("requestsSent", unpaidRequests);
        viewModel.put("total", total);
        context.render("paymentrequests_sent.html", viewModel);
    };


    public static final Handler requestReceived = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);

        Collection<PaymentRequest> requestsReceived = expensesDAO.findPaymentRequestsReceived(personLoggedIn);

        MonetaryAmount total = Monetary.getDefaultAmountFactory()
                .setCurrency("ZAR")
                .setNumber(0)
                .create();

        for (PaymentRequest expense : requestsReceived) {
            total = total.add(expense.getAmountToPay());
        }

        Map<String, Object> viewModel = new HashMap<>();
        viewModel.put("requestsReceived", requestsReceived);
        viewModel.put("total", total);
        context.render("paymentrequests_received.html", viewModel);
    };


    public static final Handler loadProcess = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);

        String fullUrl = context.fullUrl();
        String[] split = fullUrl.split("=");
        UUID checkingID = UUID.fromString(split[1]);
        Optional<Expense> optionalExpense = expensesDAO.get(checkingID);
        Expense requestsToSend = optionalExpense.get();

        Collection<PaymentRequest> requestsSent = expensesDAO.findPaymentRequestsSent(personLoggedIn);

        MonetaryAmount total = Monetary.getDefaultAmountFactory()
                .setCurrency("ZAR")
                .setNumber(0)
                .create();

        for (PaymentRequest expense : requestsSent) {
            if (requestsToSend.equals(expense.getExpense())) {
                total = total.add(expense.getAmountToPay());
            }
        }

        Map<String, Object> viewModel = new HashMap<>();
        viewModel.put("requestsToSend", requestsToSend);
        viewModel.put("requestsSent", requestsSent);
        viewModel.put("total", total);

        context.render("process.html", viewModel);
    };


    public static final Handler loadUpdate = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);

        String fullUrl = context.fullUrl();
        String[] split = fullUrl.split("=");
        UUID checkingID = UUID.fromString(split[1]);
        Optional<Expense> optionalExpense = expensesDAO.get(checkingID);
        Expense expense = optionalExpense.get();

        String who = context.formParamAsClass("email", String.class)
                .check(Objects::nonNull, "Person to pay is required")
                .get();
        int paid = context.formParamAsClass("amount", Integer.class)
                .check(Objects::nonNull, "Amount is required")
                .get();
        String dueDate = context.formParamAsClass("date", String.class)
                .check(Objects::nonNull, "Date is required")
                .get();
        LocalDate date = LocalDate.parse(dueDate, DateHelper.DD_MM_YYYY);

        PaymentRequest paymentRequest = expense.requestPayment(new Person(who), MoneyHelper.amountOf(paid), date);

        context.sessionAttribute("paymentrequest", paymentRequest);
        context.redirect(Routes.PROCESS + "?expenseId=" + split[1]);
    };


    public static final Handler pay = context -> {
        ExpenseDAO expensesDAO = ServiceRegistry.lookup(ExpenseDAO.class);
        Person personLoggedIn = WeShareServer.getPersonLoggedIn(context);

        String pId = context.formParamAsClass("pid", String.class)
                .check(Objects::nonNull, "Person to pay is required")
                .get();
        UUID payId = UUID.fromString(pId);

        String eId = context.formParamAsClass("eid", String.class)
                .check(Objects::nonNull, "Person to pay is required")
                .get();
        UUID expensesId = UUID.fromString(eId);
        Optional<Expense> optionalExpense = expensesDAO.get(expensesId);
        Expense expense = optionalExpense.get();

        String amount = context.formParamAsClass("amount", String.class)
                .check(Objects::nonNull, "Person to pay is required")
                .get();
        String[] parts = amount.split(" ");
        float change = Float.parseFloat(parts[1]);

        Expense newExpense = new Expense(personLoggedIn, expense.getDescription(), MoneyHelper.amountOf((long) change), DateHelper.TODAY);
        expensesDAO.save(newExpense);
        expense.payPaymentRequest(payId, personLoggedIn, DateHelper.TODAY);

        context.redirect(Routes.PAYMENT_REQUEST_RECEIVED);
    };
}
