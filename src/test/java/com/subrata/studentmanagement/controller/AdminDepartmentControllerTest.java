package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.DepartmentRequestDTO;
import com.subrata.studentmanagement.dto.DepartmentResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.DepartmentAlreadyExistsException;
import com.subrata.studentmanagement.exception.DepartmentNotFoundException;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.DepartmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(AdminDepartmentController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminDepartmentControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private DepartmentService departmentService;
    @MockitoBean
    private UserAccountRepository userAccountRepository;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    @org.junit.jupiter.api.BeforeEach
    void configureAuthenticatedTestAccount() {
        lenient()
                .when(userAccountRepository.findByLoginId(any(String.class)))
                .thenAnswer(invocation -> {
                    String loginId = invocation.getArgument(0);
                    UserAccount account = new UserAccount(
                            loginId,
                            "encoded-test-password",
                            Role.STUDENT
                    );
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return java.util.Optional.of(account);
                });
    }
    @Test
    void adminShouldCreateDepartmentSuccessfully() throws Exception {
        DepartmentResponseDTO response = new DepartmentResponseDTO(
                1L,
                "CSE",
                "Computer Science and Engineering",
                true
        );
        when(departmentService.createDepartment(
                new DepartmentRequestDTO(
                        "CSE",
                        "Computer Science and Engineering"
                )
        )).thenReturn(response);
        mockMvc.perform(post("/api/admin/departments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentCode": "CSE",
                                  "departmentName": "Computer Science and Engineering"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.departmentCode").value("CSE"))
                .andExpect(jsonPath("$.departmentName")
                        .value("Computer Science and Engineering"))
                .andExpect(jsonPath("$.active").value(true));
        verify(departmentService).createDepartment(any(DepartmentRequestDTO.class));
    }
    @Test
    void duplicateDepartmentCodeShouldReturnConflict() throws Exception {
        when(departmentService.createDepartment(any(DepartmentRequestDTO.class)))
                .thenThrow(new DepartmentAlreadyExistsException(
                        "Department code already exists: CSE"
                ));
        mockMvc.perform(post("/api/admin/departments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentCode": "CSE",
                                  "departmentName": "Computer Science"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Department code already exists: CSE"));
    }
    @Test
    void blankDepartmentCodeShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/departments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentCode": " ",
                                  "departmentName": "Computer Science"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void tooShortDepartmentCodeShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/departments")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentCode": "C",
                                  "departmentName": "Computer Science"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void adminShouldGetAllDepartmentsWithPagination() throws Exception {
        DepartmentResponseDTO department = new DepartmentResponseDTO(
                1L,
                "CSE",
                "Computer Science",
                true
        );
        Page<DepartmentResponseDTO> page = new PageImpl<>(
                List.of(department),
                PageRequest.of(0, 5),
                1
        );
        when(departmentService.getAllDepartments(0, 5, "id", "asc"))
                .thenReturn(page);
        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].departmentCode").value("CSE"))
                .andExpect(jsonPath("$.totalElements").value(1));
        verify(departmentService).getAllDepartments(0, 5, "id", "asc");
    }
    @Test
    void adminShouldGetDepartmentsUsingCustomPaginationParameters()
            throws Exception {
        Page<DepartmentResponseDTO> page = new PageImpl<>(
                List.of(),
                PageRequest.of(1, 10),
                0
        );
        when(departmentService.getAllDepartments(1, 10, "departmentCode", "desc"))
                .thenReturn(page);
        mockMvc.perform(get("/api/admin/departments")
                        .param("page", "1")
                        .param("size", "10")
                        .param("sortBy", "departmentCode")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.size").value(10));
        verify(departmentService).getAllDepartments(
                1,
                10,
                "departmentCode",
                "desc"
        );
    }
    @Test
    void adminShouldGetActiveDepartments() throws Exception {
        when(departmentService.getActiveDepartments())
                .thenReturn(List.of(
                        new DepartmentResponseDTO(
                                1L,
                                "CSE",
                                "Computer Science",
                                true
                        )
                ));
        mockMvc.perform(get("/api/admin/departments/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].departmentCode").value("CSE"))
                .andExpect(jsonPath("$[0].active").value(true));
        verify(departmentService).getActiveDepartments();
    }
    @Test
    void adminShouldGetDepartmentById() throws Exception {
        when(departmentService.getDepartmentById(1L))
                .thenReturn(new DepartmentResponseDTO(
                        1L,
                        "CSE",
                        "Computer Science",
                        true
                ));
        mockMvc.perform(get("/api/admin/departments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.departmentCode").value("CSE"));
        verify(departmentService).getDepartmentById(1L);
    }
    @Test
    void missingDepartmentShouldReturnNotFound() throws Exception {
        when(departmentService.getDepartmentById(999L))
                .thenThrow(new DepartmentNotFoundException(
                        "Department not found with ID: 999"
                ));
        mockMvc.perform(get("/api/admin/departments/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Department not found with ID: 999"));
    }
    @Test
    void adminShouldUpdateDepartmentSuccessfully() throws Exception {
        when(departmentService.updateDepartment(
                org.mockito.ArgumentMatchers.eq(1L),
                any(DepartmentRequestDTO.class)
        )).thenReturn(new DepartmentResponseDTO(
                1L,
                "CSE",
                "Computer Science and Engineering",
                true
        ));
        mockMvc.perform(put("/api/admin/departments/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentCode": "CSE",
                                  "departmentName": "Computer Science and Engineering"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.departmentName")
                        .value("Computer Science and Engineering"));
        verify(departmentService).updateDepartment(
                org.mockito.ArgumentMatchers.eq(1L),
                any(DepartmentRequestDTO.class)
        );
    }
    @Test
    void adminShouldDeactivateDepartment() throws Exception {
        when(departmentService.updateDepartmentStatus(1L, false))
                .thenReturn(new DepartmentResponseDTO(
                        1L,
                        "CSE",
                        "Computer Science",
                        false
                ));
        mockMvc.perform(patch("/api/admin/departments/1/status")
                        .with(csrf())
                        .param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        verify(departmentService).updateDepartmentStatus(1L, false);
    }
    @Test
    void adminShouldActivateDepartment() throws Exception {
        when(departmentService.updateDepartmentStatus(1L, true))
                .thenReturn(new DepartmentResponseDTO(
                        1L,
                        "CSE",
                        "Computer Science",
                        true
                ));
        mockMvc.perform(patch("/api/admin/departments/1/status")
                        .with(csrf())
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        verify(departmentService).updateDepartmentStatus(1L, true);
    }
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessDepartmentAdministration() throws Exception {
        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessDepartmentAdministration() throws Exception {
        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isForbidden());
    }
}