package l1j.server.server.datatables;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import l1j.server.L1DatabaseFactory;

public class CustomAutopayDao {

    public static class AutopayOrder {
        public int id;
        public int payAmt;
    }

    private Connection getConnection() throws SQLException {
        return L1DatabaseFactory.getInstance().getConnection();
    }

    /** 查詢：此帳號所有「已付款、未領取」的訂單 */
    public List<AutopayOrder> listClaimable(String account) throws SQLException {
        List<AutopayOrder> list = new ArrayList<>();

        String sql = "SELECT ID, PayAmt FROM custom_autopay " +
                     "WHERE AID=? AND RtnCode=1 AND GiveStatus=0 " +
                     "ORDER BY ID ASC";

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, account);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AutopayOrder o = new AutopayOrder();
                    o.id = rs.getInt("ID");
                    o.payAmt = rs.getInt("PayAmt");
                    list.add(o);
                }
            }
        }

        return list;
    }

    /**
     * 更新：原子領取（防止重複領）
     * 成功回傳 true，代表這筆訂單被你領走了
     */
    public boolean claimOne(int id, int payAmt) throws SQLException {
        String sql = "UPDATE custom_autopay " +
                     "SET GiveStatus=?, GiveDate=NOW() " +
                     "WHERE ID=? AND RtnCode=1 AND GiveStatus=0";

        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, payAmt); // 你想用 GiveStatus 記錄領取金額
            ps.setInt(2, id);

            return ps.executeUpdate() == 1;
        }
    }
}