package com.cafe.management.service;

import com.cafe.management.dao.BillSplitDAO;
import com.cafe.management.dao.CafeTableDAO;
import com.cafe.management.dao.OrderDAO;
import com.cafe.management.db.DBConnection;
import com.cafe.management.model.BillSplit;
import com.cafe.management.model.Order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BillSplitService {

    private final BillSplitDAO billSplitDAO = new BillSplitDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final CafeTableDAO tableDAO = new CafeTableDAO();

    public List<BillSplit> createEqualSplit(Order order, int numShares) throws SQLException {
        if (numShares < 1) {
            throw new IllegalArgumentException("Shares must be at least 1");
        }

        BigDecimal total = BigDecimal.valueOf(order.getTotalAmount());
        BigDecimal count = BigDecimal.valueOf(numShares);
        BigDecimal baseShare = total.divide(count, 2, RoundingMode.FLOOR);
        BigDecimal assigned = baseShare.multiply(BigDecimal.valueOf(numShares - 1));
        BigDecimal lastShare = total.subtract(assigned).setScale(2, RoundingMode.HALF_UP);

        List<BillSplit> splits = new ArrayList<>();

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                billSplitDAO.deleteByOrder(conn, order.getId());

                for (int i = 1; i <= numShares; i++) {
                    BigDecimal amt = (i == numShares) ? lastShare : baseShare;
                    BillSplit split = new BillSplit(order, "EQUAL", i, numShares, amt.doubleValue());
                    splits.add(billSplitDAO.save(conn, split));
                }

                orderDAO.updateOrderStatusAndPayment(conn, order.getId(), "BILL_REQUESTED", "PARTIALLY_PAID", order.getPaymentMethod());
                tableDAO.updateStatus(conn, order.getTable().getId(), "BILL_REQUESTED");
                conn.commit();

                order.setPaymentStatus("PARTIALLY_PAID");
                order.setStatus("BILL_REQUESTED");
                OrderService.notifyManagerWebSocket(order.getTenant().getSlug(), "BILL_SPLIT_UPDATED", order);
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }

        return splits;
    }
}
