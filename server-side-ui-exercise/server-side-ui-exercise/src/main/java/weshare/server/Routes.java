package weshare.server;

import weshare.controller.*;
import weshare.model.Expense;

import static io.javalin.apibuilder.ApiBuilder.get;
import static io.javalin.apibuilder.ApiBuilder.post;

public class Routes {
    public static final String LOGIN_PAGE = "/";
    public static final String LOGIN_ACTION = "/login.action";
    public static final String LOGOUT = "/logout";
    public static final String EXPENSES = "/expenses";
    public static final String PAYMENT_REQUEST_SENT = "/paymentrequests_sent";
    public static final String PAYMENT_REQUEST_RECEIVED = "/paymentrequests_received";
    public static final String NEW_EXPENSE = "/newexpense";
    public static final String ADD_NEW_EXPENSE = "/expenses.action";
    public static final String PROCESS = "/paymentrequest";
    public static final String UPDATE = "/paymentrequest.action";
    public static final String PAY_UP = "/payment.action";

    public static void configure(WeShareServer server) {
        server.routes(() -> {
            post(LOGIN_ACTION,  PersonController.login);
            get(LOGOUT,         PersonController.logout);
            get(EXPENSES,           ExpensesController.view);
            get(PAYMENT_REQUEST_SENT, PaymentController.requestSent);
            get(PAYMENT_REQUEST_RECEIVED, PaymentController.requestReceived);
            get(NEW_EXPENSE, ExpensesController.newExpenseView);
            post(ADD_NEW_EXPENSE, ExpensesController.addNewExpense);
            get(PROCESS, PaymentController.loadProcess);
            post(UPDATE, PaymentController.loadUpdate);
            post(PAY_UP, PaymentController.pay);
        });
    }
}
