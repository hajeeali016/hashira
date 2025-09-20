#include <iostream>
#include <vector>
#include <string>
#include <algorithm>
#include <regex>
#include <fstream>
#include <numeric>

// A placeholder for the large prime number.
// NOTE: A real-world solution for the original problem would require a big integer library
// to handle the 256-bit prime number, as 'long long' is insufficient.
const long long PRIME = 1000000007;

// Function to calculate a^b mod m using modular exponentiation.
long long power(long long base, long long exp) {
    long long res = 1;
    base %= PRIME;
    while (exp > 0) {
        if (exp % 2 == 1) res = (res * base) % PRIME;
        base = (base * base) % PRIME;
        exp /= 2;
    }
    return res;
}

// Function to find the modular inverse of n under modulus p.
// This is equivalent to n^(p-2) mod p, by Fermat's Little Theorem.
long long modInverse(long long n) {
    return power(n, PRIME - 2);
}

// Represents and performs operations on polynomials using vectors of long long for coefficients.
// Index i stores the coefficient for x^i.
class Polynomial {
public:
    // Adds two polynomials p1 and p2, with all operations done modulo PRIME.
    static std::vector<long long> add(const std::vector<long long>& p1, const std::vector<long long>& p2) {
        int max_degree = std::max(p1.size(), p2.size());
        std::vector<long long> result(max_degree, 0);

        for (size_t i = 0; i < p1.size(); ++i) {
            result[i] = (result[i] + p1[i]) % PRIME;
        }
        for (size_t i = 0; i < p2.size(); ++i) {
            result[i] = (result[i] + p2[i]) % PRIME;
        }
        return result;
    }

    // Multiplies two polynomials p1 and p2, with all operations done modulo PRIME.
    static std::vector<long long> multiply(const std::vector<long long>& p1, const std::vector<long long>& p2) {
        int new_degree = p1.size() + p2.size() - 2;
        std::vector<long long> result(new_degree + 1, 0);

        for (size_t i = 0; i < p1.size(); ++i) {
            for (size_t j = 0; j < p2.size(); ++j) {
                result[i + j] = (result[i + j] + (p1[i] * p2[j]) % PRIME) % PRIME;
            }
        }
        return result;
    }
};

// Helper to extract values from JSON string using regex.
std::string extractValue(const std::string& json, const std::string& regex_str) {
    std::regex pattern(regex_str);
    std::smatch match;
    if (std::regex_search(json, match, pattern)) {
        return match[1].str();
    }
    throw std::runtime_error("Pattern not found: " + regex_str);
}

// Helper to extract a nested value from JSON string using regex.
// This is specific to the new input format's "keys" object.
std::string extractNestedValue(const std::string& json, const std::string& inner_key) {
    std::regex pattern("\"keys\":\\s*\\{[^{}]*\"" + inner_key + "\":\\s*(\\d+)");
    std::smatch match;
    if (std::regex_search(json, match, pattern)) {
        return match[1].str();
    }
    throw std::runtime_error("Nested key not found: " + inner_key);
}

// Helper to read a file's contents into a String.
std::string readFile(const std::string& filePath) {
    std::ifstream file(filePath);
    if (!file.is_open()) {
        throw std::runtime_error("Could not open file: " + filePath);
    }
    return std::string((std::istreambuf_iterator<char>(file)), std::istreambuf_iterator<char>());
}

void solve(const std::string& json) {
    // Read n and k from the nested "keys" object.
    int n = std::stoi(extractNestedValue(json, "n"));
    int k = std::stoi(extractNestedValue(json, "k"));
    
    // The problem statement implies using the first k roots to solve the polynomial.
    std::vector<long long> x_coords(k);
    std::vector<long long> y_coords(k);

    for (int i = 0; i < k; ++i) {
        int pointIndex = i + 1;
        x_coords[i] = pointIndex;

        std::string pointKey = "\"" + std::to_string(pointIndex) + "\"";
        std::string baseStr = extractValue(json, pointKey + ":\\s*\\{\\s*\"base\":\\s*\"(\\d+)\"");
        std::string valueStr = extractValue(json, pointKey + ":\\s*\\{\\s*\"base\":\\s*\"\\d+\",\\s*\"value\":\\s*\"([a-z0-9]+)\"");
        
        int base = std::stoi(baseStr);
        // Using standard library functions to convert from base string to long long.
        y_coords[i] = std::stoll(valueStr, nullptr, base);
    }

    // --- Lagrange Interpolation ---
    std::vector<long long> final_polynomial(k, 0);

    for (int j = 0; j < k; ++j) {
        std::vector<long long> numerator_poly = { 1 };
        long long denominator = 1;

        for (int i = 0; i < k; ++i) {
            if (i == j) continue;
            std::vector<long long> term = { (PRIME - x_coords[i]) % PRIME, 1 };
            numerator_poly = Polynomial::multiply(numerator_poly, term);
            denominator = (denominator * (x_coords[j] - x_coords[i] + PRIME)) % PRIME;
        }

        long long yj = y_coords[j];
        long long denominator_inverse = modInverse(denominator);

        std::vector<long long> term_polynomial(numerator_poly.size());
        for(size_t i = 0; i < numerator_poly.size(); ++i) {
            term_polynomial[i] = (((yj * numerator_poly[i]) % PRIME) * denominator_inverse) % PRIME;
        }
        
        final_polynomial = Polynomial::add(final_polynomial, term_polynomial);
    }
    
    // **Print only the final coefficient (highest degree term).**
    int highest_degree = final_polynomial.size() - 1;
    long long final_coefficient = final_polynomial[highest_degree];
    std::cout << final_coefficient << std::endl;
}

int main() {
    try {
        // --- Test Case 1 from file ---
        std::cout << "--- Solving Test Case 1 ---" << std::endl;
        std::string json1 = readFile("input1.json");
        solve(json1);

        std::cout << std::endl << std::string(40, '=') << std::endl << std::endl;

        // --- Test Case 2 from file ---
        std::cout << "--- Solving Test Case 2 ---" << std::endl;
        std::string json2 = readFile("input2.json");
        solve(json2);

    } catch (const std::exception& e) {
        std::cerr << "Error: " << e.what() << std::endl;
        return 1;
    }
    return 0;
}
