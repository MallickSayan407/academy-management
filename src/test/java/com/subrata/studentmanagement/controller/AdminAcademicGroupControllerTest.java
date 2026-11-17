package com.subrata.studentmanagement.controller;
import com.subrata.studentmanagement.dto.AcademicGroupRequestDTO;
import com.subrata.studentmanagement.dto.AcademicGroupResponseDTO;
import com.subrata.studentmanagement.entity.Role;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AcademicGroupAlreadyExistsException;
import com.subrata.studentmanagement.exception.AcademicGroupNotFoundException;
import com.subrata.studentmanagement.exception.ClassTeacherAlreadyAssignedException;
import com.subrata.studentmanagement.exception.GlobalExceptionHandler;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import com.subrata.studentmanagement.security.CustomUserDetailsService;
import com.subrata.studentmanagement.security.SecurityConfig;
import com.subrata.studentmanagement.service.AcademicGroupService;
import org.junit.jupiter.api.BeforeEach;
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
import java.util.Optional;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
@WebMvcTest(AdminAcademicGroupController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
@WithMockUser(username = "admin01", roles = "ADMIN")
class AdminAcademicGroupControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AcademicGroupService academicGroupService;
    @MockitoBean
    private UserAccountRepository userAccountRepository;
    @MockitoBean
    private AuthenticationManager authenticationManager;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    @BeforeEach
    void configureAuthenticatedTestAccount() {
        lenient()
                .when(userAccountRepository.findByLoginId(any(String.class)))
                .thenAnswer(invocation -> {
                    String loginId = invocation.getArgument(0);
                    UserAccount account = new UserAccount(
                            loginId,
                            "encoded-test-password",
                            Role.ADMIN
                    );
                    account.setEnabled(true);
                    account.setPasswordChangeRequired(false);
                    return Optional.of(account);
                });
    }
    private AcademicGroupResponseDTO sampleGroup() {
        return new AcademicGroupResponseDTO(
                1L,
                1L,
                "CSE",
                "Computer Science and Engineering",
                1L,
                1,
                "Semester 1",
                null,
                null,
                null,
                true
        );
    }
    private Page<AcademicGroupResponseDTO> samplePage() {
        return new PageImpl<>(
                List.of(sampleGroup()),
                PageRequest.of(0, 5),
                1
        );
    }
    // ============================================================
    // CREATE ACADEMIC GROUP
    // ============================================================
    @Test
    void adminShouldCreateAcademicGroupSuccessfully() throws Exception {
        when(academicGroupService.createAcademicGroup(
                new AcademicGroupRequestDTO(1L, 1L)
        )).thenReturn(sampleGroup());
        mockMvc.perform(post("/api/admin/academic-groups")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentId": 1,
                                  "semesterId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.departmentCode").value("CSE"))
                .andExpect(jsonPath("$.semesterNumber").value(1))
                .andExpect(jsonPath("$.active").value(true));
        verify(academicGroupService).createAcademicGroup(
                new AcademicGroupRequestDTO(1L, 1L)
        );
    }
    @Test
    void duplicateAcademicGroupShouldReturnConflict() throws Exception {
        when(academicGroupService.createAcademicGroup(
                any(AcademicGroupRequestDTO.class)
        )).thenThrow(new AcademicGroupAlreadyExistsException(
                "Academic group already exists for this department and semester"
        ));
        mockMvc.perform(post("/api/admin/academic-groups")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentId": 1,
                                  "semesterId": 1
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Academic group already exists for this department and semester"));
    }
    @Test
    void missingDepartmentIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/academic-groups")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "semesterId": 1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    @Test
    void nonPositiveDepartmentIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(post("/api/admin/academic-groups")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentId": 0,
                                  "semesterId": 1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    // ============================================================
    // GET ACADEMIC GROUPS
    // ============================================================
    @Test
    void adminShouldGetAllAcademicGroupsWithPagination() throws Exception {
        when(academicGroupService.getAllAcademicGroups(0, 5, "id", "asc"))
                .thenReturn(samplePage());
        mockMvc.perform(get("/api/admin/academic-groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].departmentCode").value("CSE"))
                .andExpect(jsonPath("$.totalElements").value(1));
        verify(academicGroupService).getAllAcademicGroups(
                0, 5, "id", "asc"
        );
    }
    @Test
    void adminShouldGetAcademicGroupsWithCustomPagination() throws Exception {
        Page<AcademicGroupResponseDTO> page = new PageImpl<>(
                List.of(),
                PageRequest.of(1, 10),
                0
        );
        when(academicGroupService.getAllAcademicGroups(
                1, 10, "active", "desc"
        )).thenReturn(page);
        mockMvc.perform(get("/api/admin/academic-groups")
                        .param("page", "1")
                        .param("size", "10")
                        .param("sortBy", "active")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.size").value(10));
        verify(academicGroupService).getAllAcademicGroups(
                1, 10, "active", "desc"
        );
    }
    @Test
    void adminShouldGetAcademicGroupById() throws Exception {
        when(academicGroupService.getAcademicGroupById(1L))
                .thenReturn(sampleGroup());
        mockMvc.perform(get("/api/admin/academic-groups/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.departmentCode").value("CSE"));
        verify(academicGroupService).getAcademicGroupById(1L);
    }
    @Test
    void missingAcademicGroupShouldReturnNotFound() throws Exception {
        when(academicGroupService.getAcademicGroupById(999L))
                .thenThrow(new AcademicGroupNotFoundException(
                        "Academic group not found with ID: 999"
                ));
        mockMvc.perform(get("/api/admin/academic-groups/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Academic group not found with ID: 999"));
    }
    // ============================================================
    // UPDATE ACADEMIC GROUP
    // ============================================================
    @Test
    void adminShouldUpdateAcademicGroupSuccessfully() throws Exception {
        when(academicGroupService.updateAcademicGroup(
                eq(1L),
                any(AcademicGroupRequestDTO.class)
        )).thenReturn(sampleGroup());
        mockMvc.perform(put("/api/admin/academic-groups/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentId": 1,
                                  "semesterId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.departmentCode").value("CSE"));
        verify(academicGroupService).updateAcademicGroup(
                eq(1L),
                any(AcademicGroupRequestDTO.class)
        );
    }
    // ============================================================
    // CLASS TEACHER ASSIGNMENT
    // ============================================================
    @Test
    void adminShouldAssignClassTeacher() throws Exception {
        AcademicGroupResponseDTO response =
                new AcademicGroupResponseDTO(
                        1L,
                        1L,
                        "CSE",
                        "Computer Science and Engineering",
                        1L,
                        1,
                        "Semester 1",
                        10L,
                        "Test Teacher",
                        "teacher@example.com",
                        true
                );
        when(academicGroupService.assignClassTeacher(1L, 10L))
                .thenReturn(response);
        mockMvc.perform(patch(
                        "/api/admin/academic-groups/1/class-teacher"
                )
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "teacherId": 10
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classTeacherId").value(10))
                .andExpect(jsonPath("$.classTeacherName")
                        .value("Test Teacher"));
        verify(academicGroupService).assignClassTeacher(1L, 10L);
    }
    @Test
    void adminShouldUnassignClassTeacher() throws Exception {
        when(academicGroupService.assignClassTeacher(1L, null))
                .thenReturn(sampleGroup());
        mockMvc.perform(patch(
                        "/api/admin/academic-groups/1/class-teacher"
                )
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "teacherId": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classTeacherId").doesNotExist());
        verify(academicGroupService).assignClassTeacher(1L, null);
    }
    @Test
    void alreadyAssignedTeacherShouldReturnConflict() throws Exception {
        when(academicGroupService.assignClassTeacher(1L, 10L))
                .thenThrow(new ClassTeacherAlreadyAssignedException(
                        "Teacher is already assigned as class teacher to another academic group"
                ));
        mockMvc.perform(patch(
                        "/api/admin/academic-groups/1/class-teacher"
                )
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "teacherId": 10
                                }
                                """))
                .andExpect(status().isConflict());
    }
    @Test
    void nonPositiveTeacherIdShouldReturnBadRequest() throws Exception {
        mockMvc.perform(patch(
                        "/api/admin/academic-groups/1/class-teacher"
                )
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "teacherId": 0
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
    // ============================================================
    // ACTIVATE / DEACTIVATE ACADEMIC GROUP
    // ============================================================
    @Test
    void adminShouldDeactivateAcademicGroup() throws Exception {
        AcademicGroupResponseDTO inactiveGroup =
                new AcademicGroupResponseDTO(
                        1L,
                        1L,
                        "CSE",
                        "Computer Science and Engineering",
                        1L,
                        1,
                        "Semester 1",
                        null,
                        null,
                        null,
                        false
                );
        when(academicGroupService.updateAcademicGroupStatus(1L, false))
                .thenReturn(inactiveGroup);
        mockMvc.perform(patch(
                        "/api/admin/academic-groups/1/status"
                )
                        .with(csrf())
                        .param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        verify(academicGroupService)
                .updateAcademicGroupStatus(1L, false);
    }
    @Test
    void adminShouldActivateAcademicGroup() throws Exception {
        when(academicGroupService.updateAcademicGroupStatus(1L, true))
                .thenReturn(sampleGroup());
        mockMvc.perform(patch(
                        "/api/admin/academic-groups/1/status"
                )
                        .with(csrf())
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        verify(academicGroupService)
                .updateAcademicGroupStatus(1L, true);
    }
    // ============================================================
    // FILTER BY DEPARTMENT / SEMESTER
    // ============================================================
    @Test
    void adminShouldGetAcademicGroupsByDepartment() throws Exception {
        when(academicGroupService.getAcademicGroupsByDepartment(
                1L, 0, 5, "id", "asc"
        )).thenReturn(samplePage());
        mockMvc.perform(get(
                        "/api/admin/academic-groups/department/1"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].departmentCode")
                        .value("CSE"));
        verify(academicGroupService).getAcademicGroupsByDepartment(
                1L, 0, 5, "id", "asc"
        );
    }
    @Test
    void adminShouldGetAcademicGroupsBySemester() throws Exception {
        when(academicGroupService.getAcademicGroupsBySemester(
                1L, 0, 5, "id", "asc"
        )).thenReturn(samplePage());
        mockMvc.perform(get(
                        "/api/admin/academic-groups/semester/1"
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].semesterNumber")
                        .value(1));
        verify(academicGroupService).getAcademicGroupsBySemester(
                1L, 0, 5, "id", "asc"
        );
    }
    // ============================================================
    // ROLE-BASED ACCESS
    // ============================================================
    @Test
    @WithMockUser(username = "teacher01", roles = "TEACHER")
    void teacherShouldNotAccessAcademicGroupAdministration()
            throws Exception {
        mockMvc.perform(get("/api/admin/academic-groups"))
                .andExpect(status().isForbidden());
    }
    @Test
    @WithMockUser(username = "student01", roles = "STUDENT")
    void studentShouldNotAccessAcademicGroupAdministration()
            throws Exception {
        mockMvc.perform(get("/api/admin/academic-groups"))
                .andExpect(status().isForbidden());
    }
}