package com.recovery.crm.config;

import com.recovery.crm.entity.Employee;
import com.recovery.crm.entity.Region;
import com.recovery.crm.entity.RoleEntity;
import com.recovery.crm.entity.UserRegionAssignment;
import com.recovery.crm.repository.EmployeeRepository;
import com.recovery.crm.repository.RegionRepository;
import com.recovery.crm.repository.RoleRepository;
import com.recovery.crm.repository.UserRegionAssignmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final RegionRepository regionRepository;
    private final UserRegionAssignmentRepository userRegionAssignmentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(EmployeeRepository employeeRepository,
                      RoleRepository roleRepository,
                      RegionRepository regionRepository,
                      UserRegionAssignmentRepository userRegionAssignmentRepository,
                      PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.roleRepository = roleRepository;
        this.regionRepository = regionRepository;
        this.userRegionAssignmentRepository = userRegionAssignmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        RoleEntity headRole = ensureRole("HEAD", "Organization Head with full multi-region access");
        RoleEntity rhRole = ensureRole("REGIONAL_HEAD", "Regional Head managing assigned regions and employees");
        RoleEntity empRole = ensureRole("EMPLOYEE", "Recovery Employee handling assigned customers");

        Region ap = ensureRegion("Andhra Pradesh", "AP", "Vijayawada, Vizag & AP recovery zone", Region.Status.ACTIVE);
        Region ka = ensureRegion("Karnataka", "KA", "Bengaluru & Karnataka recovery zone", Region.Status.ACTIVE);
        Region kl = ensureRegion("Kerala", "KL", "Kochi & Kerala recovery zone", Region.Status.ACTIVE);
        Region tn = ensureRegion("Tamil Nadu", "TN", "Chennai & Tamil Nadu recovery zone", Region.Status.ACTIVE);
        Region tg = ensureRegion("Telangana", "TG", "Hyderabad & Telangana recovery zone", Region.Status.ACTIVE);

        if (employeeRepository.count() > 0) {
            employeeRepository.findByRoleOrderByFullNameAsc(Employee.Role.HEAD).stream()
                    .filter(u -> "Vikram Rao".equalsIgnoreCase(u.getFullName()))
                    .forEach(u -> {
                        u.setFullName("M Ramakrishna");
                        employeeRepository.save(u);
                    });
            return;
        }

        Employee head = createUser("EMP-001", "M Ramakrishna", "ramakrishna.m@finrecover.local", "9849001001",
                Employee.Role.HEAD, headRole, null, null);

        Employee rhMeghana = createUser("RH-001", "Meghana", "meghana.rh@finrecover.local", "9849001002",
                Employee.Role.REGIONAL_HEAD, rhRole, ap, head.getId());
        assignRegionToUser(rhMeghana, ap, head.getId());

        Employee rhRanjitha = createUser("RH-002", "Ranjitha", "ranjitha.rh@finrecover.local", "9849001003",
                Employee.Role.REGIONAL_HEAD, rhRole, ka, head.getId());
        assignRegionToUser(rhRanjitha, ka, head.getId());

        Employee rhPriya = createUser("RH-003", "Priya", "priya.rh@finrecover.local", "9849001004",
                Employee.Role.REGIONAL_HEAD, rhRole, kl, head.getId());
        assignRegionToUser(rhPriya, kl, head.getId());
        assignRegionToUser(rhPriya, tn, head.getId());

        Employee rhDevi = createUser("RH-004", "Devi", "devi.rh@finrecover.local", "9849001005",
                Employee.Role.REGIONAL_HEAD, rhRole, tg, head.getId());
        assignRegionToUser(rhDevi, tg, head.getId());

        log.info("Seeded default Regions, Head (M Ramakrishna), and initial Regional Head assignments.");
    }

    private RoleEntity ensureRole(String name, String description) {
        return roleRepository.findByNameIgnoreCase(name).orElseGet(() -> {
            RoleEntity role = new RoleEntity();
            role.setName(name);
            role.setDescription(description);
            return roleRepository.save(role);
        });
    }

    private Region ensureRegion(String name, String code, String description, Region.Status status) {
        return regionRepository.findByNameIgnoreCase(name).orElseGet(() -> {
            Region r = new Region();
            r.setName(name);
            r.setCode(code);
            r.setDescription(description);
            r.setStatus(status);
            return regionRepository.save(r);
        });
    }

    private Employee createUser(String code, String fullName, String email, String phone,
                                Employee.Role role, RoleEntity roleEntity, Region region, Long managerId) {
        Employee emp = new Employee();
        emp.setEmployeeCode(code);
        emp.setFullName(fullName);
        emp.setEmail(email);
        emp.setPhone(phone);
        emp.setPasswordHash(passwordEncoder.encode("DevPass@123"));
        emp.setRole(role);
        emp.setRoleEntity(roleEntity);
        emp.setRegion(region);
        emp.setManagerId(managerId);
        emp.setActive(true);
        return employeeRepository.save(emp);
    }

    private void assignRegionToUser(Employee user, Region region, Long assignedById) {
        if (userRegionAssignmentRepository.findByUserIdAndRegionIdAndActiveTrue(user.getId(), region.getId()).isEmpty()) {
            UserRegionAssignment ura = new UserRegionAssignment();
            ura.setUser(user);
            ura.setRegion(region);
            ura.setAssignedById(assignedById);
            ura.setActive(true);
            userRegionAssignmentRepository.save(ura);
        }
    }
}
