package com.pos.system.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;

@Service public class RoleService {
    private final JdbcTemplate jdbc;
    public RoleService(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public List<Map<String,Object>> listRoles(){return jdbc.queryForList("SELECT id,name,scope,system_defined,active FROM roles WHERE active=true ORDER BY name");}
    public List<Map<String,Object>> listPermissions(){return jdbc.queryForList("SELECT id,name,description,active FROM permissions WHERE active=true ORDER BY name");}
    @Transactional public void assign(UUID actor,UUID userId,String roleName,UUID tenantId,UUID branchId){Map<String,Object> role=oneRole(roleName);String scope=(String)role.get("scope");if("PLATFORM".equals(scope)&&!has(actor,"platform.manage"))throw forbidden();if("BUSINESS".equals(scope)&&tenantId==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Business roles require a tenant scope");jdbc.update("INSERT INTO user_roles(user_id,role_id,tenant_id,branch_id) VALUES (?,?,?,?,?) ON CONFLICT (user_id,role_id,tenant_id,branch_id) DO UPDATE SET active=true",userId,role.get("id"),tenantId,branchId);}
    @Transactional public void remove(UUID actor,UUID userId,String roleName,UUID tenantId,UUID branchId){Map<String,Object> role=oneRole(roleName);if("PLATFORM".equals(role.get("scope"))&&!has(actor,"platform.manage"))throw forbidden();jdbc.update("UPDATE user_roles SET active=false WHERE user_id=? AND role_id=? AND tenant_id IS NOT DISTINCT FROM ? AND branch_id IS NOT DISTINCT FROM ?",userId,role.get("id"),tenantId,branchId);}
    private Map<String,Object> oneRole(String name){List<Map<String,Object>> rows=jdbc.queryForList("SELECT id,name,scope FROM roles WHERE name=? AND active=true",name);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown role");return rows.get(0);}
    private boolean has(UUID actor,String permission){return jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM user_roles ur JOIN role_permissions rp ON rp.role_id=ur.role_id JOIN permissions p ON p.id=rp.permission_id WHERE ur.user_id=? AND ur.active=true AND p.name=? AND p.active=true)",Boolean.class,actor,permission);}
    private ResponseStatusException forbidden(){return new ResponseStatusException(HttpStatus.FORBIDDEN,"Insufficient authorization");}
}
