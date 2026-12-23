package com.maakehaathkeladdu.service;

import com.maakehaathkeladdu.dto.Dtos.CustomerDto;
import com.maakehaathkeladdu.model.Customer;
import com.maakehaathkeladdu.repo.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customers;

    @Transactional(readOnly = true)
    public List<CustomerDto> list() {
        return customers.findAllByOrderByTotalSpendDesc().stream()
                .map(c -> new CustomerDto(c.getId(), c.getName(), c.getPhone(), c.getAddress(),
                        c.getTotalOrders(), c.getTotalSpend(), c.getLastOrderAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public String exportCsv() {
        StringBuilder sb = new StringBuilder("\uFEFFName,Phone,Address,Total Orders,Total Spend (INR),First Order,Last Order\n");
        for (Customer c : customers.findAllByOrderByTotalSpendDesc()) {
            sb.append(cell(c.getName())).append(',')
                    .append(cell(c.getPhone())).append(',')
                    .append(cell(c.getAddress())).append(',')
                    .append(c.getTotalOrders()).append(',')
                    .append(c.getTotalSpend()).append(',')
                    .append(cell(c.getFirstOrderAt() == null ? "" : c.getFirstOrderAt().toString())).append(',')
                    .append(cell(c.getLastOrderAt() == null ? "" : c.getLastOrderAt().toString())).append('\n');
        }
        return sb.toString();
    }

    /** Quotes the value and neutralises spreadsheet formulas (CSV injection). */
    private static String cell(String v) {
        if (v == null) return "\"\"";
        String s = v;
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
