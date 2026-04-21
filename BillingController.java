package com.example.demo;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;
class Customer{
    public Long id;
    public String name;
    public String email;
    public String phone;
    public LocalDateTime createdAt=LocalDateTime.now();
}
class Invoice{
    public Long id;
    public Long customerId;
    public double amount;
    public LocalDate dueDate;
    public LocalDateTime createdAt=LocalDateTime.now();
    public double paidAmount=0;
    public String getStatus(){
        if (paidAmount ==0 ){
            return "PENDING";
        }
        if (paidAmount<amount){
            return "PARTIALLY_PAID";
        }
        return "PAID";
    }
}
class Payment{
    public Long id;
    public Long invoiceId;
    public double amount;
    public LocalDate paymentDate;
    public String method;
    public String transactionNumber;
    public LocalDateTime createdAt=LocalDateTime.now();
}
@RestController
@RequestMapping("/api")
public class BillingController{
    List<Customer> customers=new ArrayList<>();
    List<Invoice> invoices=new ArrayList<>();
    List<Payment> payments=new ArrayList<>();
    @PostMapping("/customers")
    public String addCustomers(@RequestBody Customer customer){
        if (customer.name==null || customer.email==null){
            return "Name and Email are required";
        }
        for (Customer c:customers){
            if(c.email.equals(customer.email)){
                return "Email Already Exist";
            }
        }
        customers.add(customer);
        return "Customer Added Successfully";
    }
    @GetMapping("/customers")
    public List<Customer> getCustomers(){
        return customers;
    }
    @GetMapping("/customers/{id}")
    public List<Customer> getCustomersById(@PathVariable Long id){
        List<Customer> result=new ArrayList<>();
        for (Customer c:customers){
            if(c.id==id){
                result.add(c);
            }
        }
        return result;
    }
    @PutMapping("/customers/{id}")
    public String updateCustomer(@PathVariable Long id){
        for(Customer c:customers){
            if(c.id==id){
                c.phone="7397927200";
                return "Updated Phone Number Successfully";
            }
        }
        return "Customer Not Found";
    }
    @DeleteMapping("/customers/{id}")
    public String deleteCustomer(@PathVariable Long id){
        Iterator<Customer> it=customers.iterator();
        while(it.hasNext()){
            Customer c=it.next();
            if (c.id==id){
                it.remove();
                return "Customer Deleted Successfully";
            }
        }
        return "Customer Not Found";
    }
    @PostMapping("/invoices")
    public String createInvoice(@RequestBody Invoice invoice) {
        boolean customerExists = false;
        for (Customer c : customers) {
            if (c.id.equals(invoice.customerId)) {
                customerExists = true;
                break;
            }
        }
        if (!customerExists) {
            return "Customer not found";
        }
        if (invoice.amount <= 0) {
            return "Amount must be positive";
        }
        if (invoice.dueDate == null || !invoice.dueDate.isAfter(LocalDate.now())) {
            return "Due date must be in future";
        }
        invoices.add(invoice);
        return "Invoice Added Successfully";
    }
    @GetMapping("/invoices")
    public List<Invoice> getInvoices(){
        return invoices;
    }
    @GetMapping("/invoices/{id}")
    public List<Invoice> getInvoiceById(@PathVariable Long id){
        List<Invoice> result=new ArrayList<>();
        for (Invoice inv:invoices){
            if(inv.id==id){
                result.add(inv);
            }
        }
        return result;
    }
    @DeleteMapping("/invoices/{id}")
    public String deleteInvoiceById(@PathVariable Long id){
        for (Payment p : payments) {
            if (p.invoiceId.equals(id)) {
                return "Cannot delete invoice with payments";
            }
        }
        Iterator<Invoice> inv=invoices.iterator();
        while(inv.hasNext()){
            Invoice i=inv.next();
            if(i.id==id){
                inv.remove();
                return "Invoice Delete Successfully";
            }
        }
        return "Invoice Not Found";
    }
    @PostMapping("/payments")
    public String addPayment(@RequestBody Payment payment) {
        if (payment.amount <= 0) {
            return "Payment amount must be positive";
        }
        if (payment.paymentDate.isAfter(LocalDate.now())) {
            return "Payment date cannot be in the future";
        }
        for (Payment p: payments) {
            if (p.transactionNumber.equals(payment.transactionNumber)) {
                return "Transaction number must be unique";
            }
        }
        for (Invoice inv : invoices) {
            if (inv.id.equals(payment.invoiceId)) {
                if (inv.paidAmount + payment.amount > inv.amount) {
                    return "Payment exceeds invoice amount";
                }
                inv.paidAmount += payment.amount;
                payments.add(payment);
                return "Payment successful. Status: " + inv.getStatus();
            }
        }
        return "Invoice not found";
    }
    @GetMapping("/payments")
    public List<Payment> getPayments(){
        return payments;
    }
    @GetMapping("/payments/{id}")
    public List<Payment> getPaymentsById(@PathVariable Long id){
        List<Payment> result=new ArrayList<>();
        for (Payment p:payments){
            if(p.id==id){
                result.add(p);
            }
        }
        return result;
    }
    @GetMapping("/dashboard/summary")
    public Map<String, Object> getSummary(@RequestParam String startDate,@RequestParam String endDate) {
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        int totalCustomers = 0;
        int totalInvoices = 0;
        double totalInvoiceAmount = 0;
        double totalPaidAmount = 0;
        for (Customer c : customers) {
            if (!c.createdAt.toLocalDate().isBefore(start) && !c.createdAt.toLocalDate().isAfter(end)) {
                totalCustomers++;
            }
        }
        for (Invoice i : invoices) {
            if (!i.createdAt.toLocalDate().isBefore(start) && !i.createdAt.toLocalDate().isAfter(end)) {
                totalInvoices++;
                totalInvoiceAmount += i.amount;
            }
        }
        for (Payment p : payments) {
            if (!p.paymentDate.isBefore(start) && !p.paymentDate.isAfter(end)) {
                totalPaidAmount += p.amount;
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("totalCustomers", totalCustomers);
        result.put("totalInvoices", totalInvoices);
        result.put("totalAmountInvoiced", totalInvoiceAmount);
        result.put("totalAmountPaid", totalPaidAmount);
        result.put("outstandingBalance", totalInvoiceAmount - totalPaidAmount);
        return result;
    }
    @GetMapping("/dashboard/top-customers")
    public List<Map<String, Object>> topCustomers(@RequestParam String startDate, @RequestParam String endDate) {
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        Map<Long, Double> customerPayments = new HashMap<>();
        for (Payment p : payments) {
            if (!p.paymentDate.isBefore(start) && !p.paymentDate.isAfter(end)) {
                for (Invoice i : invoices) {
                    if (i.id.equals(p.invoiceId)) {
                        customerPayments.put(i.customerId, customerPayments.getOrDefault(i.customerId, 0.0) + p.amount
                        );
                    }
                }
            }
        }
        List<Map.Entry<Long, Double>> list = new ArrayList<>(customerPayments.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            Long customerId = list.get(i).getKey();
            Double total = list.get(i).getValue();
            String name = "Unknown";
            for (Customer c : customers) {
                if (c.id.equals(customerId)) {
                    name = c.name;
                }
            }
            Map<String, Object> map = new HashMap<>();
            map.put("customerName", name);
            map.put("totalPaid", total);
            result.add(map);
        }
        return result;
    }
    @GetMapping("/dashboard/monthly-revenue")
    public List<Map<String, Object>> monthlyRevenue(@RequestParam String startDate, @RequestParam String endDate) {
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        Map<String, Double> revenue = new HashMap<>();
        for (Payment p : payments) {
            if (!p.paymentDate.isBefore(start) && !p.paymentDate.isAfter(end)) {
                String month = p.paymentDate.getYear() + "-" + String.format("%02d", p.paymentDate.getMonthValue());
                revenue.put(month, revenue.getOrDefault(month, 0.0) + p.amount);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (String month : revenue.keySet()) {
            Map<String, Object> map = new HashMap<>();
            map.put("month", month);
            map.put("total", revenue.get(month));
            result.add(map);
        }
        return result;
    }
}

