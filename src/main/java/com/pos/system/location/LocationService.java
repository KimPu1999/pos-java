package com.pos.system.location;

import com.pos.system.auth.SecurityEventService;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

@Service
public class LocationService {
    private final JdbcTemplate jdbc;
    private final SecurityEventService events;
    public LocationService(JdbcTemplate jdbc, SecurityEventService events) { this.jdbc = jdbc; this.events = events; }

    @Transactional
    public LocationDtos.LocationResponse createBranch(UUID user, UUID business, LocationDtos.CreateBranchRequest r) {
        ensureMember(user, business); ensureBusinessOperational(business);
        UUID id = UUID.randomUUID(); String tz = r.timezone() == null || r.timezone().isBlank() ? businessTimezone(business) : r.timezone();
        try { jdbc.update("INSERT INTO branches(id,business_id,code,name,slug,branch_type,timezone,status,is_head_office,created_by) VALUES (?,?,?,?,?,?,?,'ACTIVE',?,?)",
                id,business,r.code().trim().toUpperCase(Locale.ROOT),r.name().trim(),slug(r.name()),r.branchType().toUpperCase(Locale.ROOT),tz,Boolean.TRUE.equals(r.headOffice()),user); }
        catch (org.springframework.dao.DuplicateKeyException e) { throw conflict("BRANCH_CODE_EXISTS", "Branch code or head office already exists"); }
        events.record(user,id,"BRANCH_CREATED","SUCCESS",null); return branch(business,id);
    }

    @Transactional
    public LocationDtos.LocationResponse createStore(UUID user, UUID business, LocationDtos.CreateStoreRequest r) {
        ensureMember(user,business); ensureBusinessOperational(business); ensureBranchOperational(business,r.branchId());
        UUID id=UUID.randomUUID();
        try { jdbc.update("INSERT INTO stores(id,business_id,branch_id,code,name,slug,store_type,status,created_by) VALUES (?,?,?,?,?,?,?,'ACTIVE',?)",id,business,r.branchId(),r.code().trim().toUpperCase(Locale.ROOT),r.name().trim(),slug(r.name()),r.storeType().toUpperCase(Locale.ROOT),user); }
        catch (org.springframework.dao.DuplicateKeyException e) { throw conflict("STORE_CODE_EXISTS", "Store code already exists"); }
        events.record(user,id,"STORE_CREATED","SUCCESS",null); return store(business,id);
    }

    @Transactional
    public LocationDtos.LocationResponse createWarehouse(UUID user, UUID business, LocationDtos.CreateWarehouseRequest r) {
        ensureMember(user,business); ensureBusinessOperational(business);
        String scope=r.ownershipScope().toUpperCase(Locale.ROOT); if (!Set.of("BUSINESS","BRANCH").contains(scope) || (scope.equals("BRANCH") != (r.branchId()!=null))) throw bad("WAREHOUSE_SCOPE_INVALID","Branch scope requires a branch; business scope cannot have one");
        if(r.branchId()!=null) ensureBranchOperational(business,r.branchId()); UUID id=UUID.randomUUID();
        try { jdbc.update("INSERT INTO warehouses(id,business_id,branch_id,ownership_scope,code,name,warehouse_type,status,created_by) VALUES (?,?,?,?,?,?,?,'ACTIVE',?)",id,business,r.branchId(),scope,r.code().trim().toUpperCase(Locale.ROOT),r.name().trim(),r.warehouseType().toUpperCase(Locale.ROOT),user); }
        catch (org.springframework.dao.DuplicateKeyException e) { throw conflict("WAREHOUSE_CODE_EXISTS", "Warehouse code already exists"); }
        events.record(user,id,"WAREHOUSE_CREATED","SUCCESS",null); return warehouse(business,id);
    }

    public List<LocationDtos.LocationResponse> branches(UUID user, UUID business) { ensureMember(user,business); return jdbc.query("SELECT id,business_id,NULL::uuid branch_id,code,name,branch_type,status,false,is_head_office,created_at FROM branches WHERE business_id=? ORDER BY name",(rs,n)->map(rs),business); }
    public List<LocationDtos.LocationResponse> stores(UUID user, UUID business, UUID branch) { ensureMember(user,business); return jdbc.query("SELECT id,business_id,branch_id,code,name,store_type,status,is_default,false,created_at FROM stores WHERE business_id=? AND (? IS NULL OR branch_id=?) ORDER BY name",(rs,n)->map(rs),business,branch,branch); }
    public List<LocationDtos.LocationResponse> warehouses(UUID user, UUID business, UUID branch) { ensureMember(user,business); return jdbc.query("SELECT id,business_id,branch_id,code,name,warehouse_type,status,is_default,false,created_at FROM warehouses WHERE business_id=? AND (? IS NULL OR branch_id=? OR ownership_scope='BUSINESS') ORDER BY name",(rs,n)->map(rs),business,branch,branch); }

    @Transactional public void changeStatus(UUID user, UUID business, String type, UUID id, String status, String reason) {
        ensureMember(user,business); if(!Set.of("ACTIVE","INACTIVE","SUSPENDED","ARCHIVED").contains(status)) throw bad("LOCATION_STATUS_INVALID","Unsupported location status");
        String table=switch(type){case "branch"->"branches";case "store"->"stores";case "warehouse"->"warehouses";default->throw bad("LOCATION_STATUS_INVALID","Unsupported location type");};
        Map<String,Object> old=jdbc.queryForMap("SELECT status FROM "+table+" WHERE business_id=? AND id=?",business,id); String previous=(String)old.get("status");
        if("ARCHIVED".equals(previous) || ("ARCHIVED".equals(status) && hasChildren(type,business,id))) throw conflict("LOCATION_LIFECYCLE_CONFLICT","Location cannot be archived in its current state");
        jdbc.update("UPDATE "+table+" SET status=?,updated_at=CURRENT_TIMESTAMP,version=version+1 WHERE business_id=? AND id=?",status,business,id);
        jdbc.update("INSERT INTO location_status_history(business_id,location_type,location_id,old_status,new_status,reason,actor_id) VALUES (?,?,?,?,?,?,?)",business,type.toUpperCase(Locale.ROOT),id,previous,status,reason,user);
        events.record(user,id,"LOCATION_"+status,"SUCCESS",null);
    }

    private boolean hasChildren(String type,UUID b,UUID id){return switch(type){case "branch"->jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM stores WHERE business_id=? AND branch_id=? AND status<>'ARCHIVED')",Boolean.class,b,id);default->false;};}
    private LocationDtos.LocationResponse branch(UUID b,UUID id){return jdbc.query("SELECT id,business_id,NULL::uuid,code,name,branch_type,status,false,is_head_office,created_at FROM branches WHERE business_id=? AND id=?",rs->{if(!rs.next())throw notFound();return map(rs);},b,id);}
    private LocationDtos.LocationResponse store(UUID b,UUID id){return jdbc.query("SELECT id,business_id,branch_id,code,name,store_type,status,is_default,false,created_at FROM stores WHERE business_id=? AND id=?",rs->{if(!rs.next())throw notFound();return map(rs);},b,id);}
    private LocationDtos.LocationResponse warehouse(UUID b,UUID id){return jdbc.query("SELECT id,business_id,branch_id,code,name,warehouse_type,status,is_default,false,created_at FROM warehouses WHERE business_id=? AND id=?",rs->{if(!rs.next())throw notFound();return map(rs);},b,id);}
    private LocationDtos.LocationResponse map(ResultSet r)throws SQLException{return new LocationDtos.LocationResponse(r.getObject(1,UUID.class),r.getObject(2,UUID.class),r.getObject(3,UUID.class),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getBoolean(8),r.getBoolean(9),r.getTimestamp(10).toInstant());}
    private void ensureMember(UUID u,UUID b){if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM business_memberships m JOIN businesses x ON x.id=m.business_id WHERE m.user_id=? AND m.business_id=? AND m.status='ACTIVE' AND x.status='ACTIVE')",Boolean.class,u,b)))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Business access denied");}
    private void ensureBusinessOperational(UUID b){if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM businesses WHERE id=? AND status='ACTIVE')",Boolean.class,b)))throw bad("BRANCH_INACTIVE","Business is not operational");}
    private void ensureBranchOperational(UUID b,UUID branch){if(!Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM branches WHERE business_id=? AND id=? AND status='ACTIVE')",Boolean.class,b,branch)))throw bad("BRANCH_INACTIVE","Branch is not operational");}
    private String businessTimezone(UUID b){return jdbc.queryForObject("SELECT timezone FROM businesses WHERE id=?",String.class,b);}
    private String slug(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","")+"-"+UUID.randomUUID().toString().substring(0,6);}
    private ResponseStatusException notFound(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Location not found");}
    private ResponseStatusException bad(String c,String m){return new ResponseStatusException(HttpStatus.BAD_REQUEST,c+": "+m);}
    private ResponseStatusException conflict(String c,String m){return new ResponseStatusException(HttpStatus.CONFLICT,c+": "+m);}
}
