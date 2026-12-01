<?php
// API REST PHP - XAMPP MySQL PT Mustika Makmur Abadi
header("Content-Type: application/json; charset=UTF-8");
header("Access-Control-Allow-Origin: *");

$host = "localhost";
$user = "root";
$pass = "";
$db   = "mma_ops";

$conn = new mysqli($host, $user, $pass, $db);

if ($conn->connect_error) {
    echo json_encode(["status" => "error", "message" => "Koneksi MySQL Gagal: " . $conn->connect_error]);
    exit();
}

$action = isset($_GET['action']) ? $_GET['action'] : '';

if ($action == 'get_orders') {
    $result = $conn->query("SELECT * FROM orders ORDER BY order_date DESC");
    $orders = [];
    while ($row = $result->fetch_assoc()) {
        $orders[] = $row;
    }
    echo json_encode(["status" => "success", "message" => "Data order berhasil diambil", "data" => $orders]);

} else if ($action == 'update_status') {
    $order_sn = isset($_GET['order_sn']) ? $_GET['order_sn'] : '';
    $status   = isset($_GET['status']) ? $_GET['status'] : '';

    $stmt = $conn->prepare("UPDATE orders SET status = ? WHERE order_sn = ?");
    $stmt->bind_param("ss", $status, $order_sn);

    if ($stmt->execute()) {
        echo json_encode(["status" => "success", "message" => "Status order $order_sn berhasil diperbarui menjadi $status"]);
    } else {
        echo json_encode(["status" => "error", "message" => "Gagal update status"]);
    }

} else {
    echo json_encode(["status" => "success", "message" => "API XAMPP MySQL (mma_ops) PT Mustika Makmur Abadi Aktif!"]);
}

$conn->close();
?>
