package com.airtribe.library.repository;

import com.airtribe.library.model.Loan;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** In-memory store for loans, including closed ones (they are the history). */
public class LoanRepository {

    private final Map<String, Loan> loansById = new LinkedHashMap<>();

    public Loan save(Loan loan) {
        loansById.put(loan.getLoanId(), loan);
        return loan;
    }

    public Optional<Loan> findById(String loanId) {
        return Optional.ofNullable(loansById.get(loanId));
    }

    public Optional<Loan> findActiveByCopy(String copyId) {
        return loansById.values().stream()
                .filter(Loan::isActive)
                .filter(loan -> loan.getCopy().getCopyId().equals(copyId))
                .findFirst();
    }

    public List<Loan> findActiveByPatron(String patronId) {
        return loansById.values().stream()
                .filter(Loan::isActive)
                .filter(loan -> loan.getPatronId().equals(patronId))
                .toList();
    }

    public List<Loan> findByPatron(String patronId) {
        List<Loan> result = new ArrayList<>();
        for (Loan loan : loansById.values()) {
            if (loan.getPatronId().equals(patronId)) {
                result.add(loan);
            }
        }
        return result;
    }

    public List<Loan> findAllActive() {
        return loansById.values().stream().filter(Loan::isActive).toList();
    }

    public List<Loan> findAll() {
        return List.copyOf(loansById.values());
    }
}
