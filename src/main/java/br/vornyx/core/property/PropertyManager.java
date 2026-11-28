package br.vornyx.core.property;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.IOException;
import java.util.*;
public final class PropertyManager {
 private final JavaPlugin plugin; private final YamlConfiguration data; private final File file; private final Map<UUID,Location[]> selections=new HashMap<>();
 public PropertyManager(JavaPlugin p){plugin=p;file=new File(p.getDataFolder(),"properties.yml");data=YamlConfiguration.loadConfiguration(file);}
 public void setPos(UUID id,int pos,Location l){Location[] a=selections.computeIfAbsent(id,k->new Location[2]);a[pos]=l.clone();}
 public Location[] selection(UUID id){return selections.get(id);}
 public boolean create(String id,String type,double price,Location a,Location b){if(data.contains("properties."+id)||a.getWorld()==null||!a.getWorld().equals(b.getWorld())||price<0||!Double.isFinite(price))return false;ConfigurationSection s=data.createSection("properties."+id);s.set("type",type);s.set("price",price);s.set("world",a.getWorld().getName());s.set("minX",Math.min(a.getBlockX(),b.getBlockX()));s.set("maxX",Math.max(a.getBlockX(),b.getBlockX()));s.set("minY",Math.min(a.getBlockY(),b.getBlockY()));s.set("maxY",Math.max(a.getBlockY(),b.getBlockY()));s.set("minZ",Math.min(a.getBlockZ(),b.getBlockZ()));s.set("maxZ",Math.max(a.getBlockZ(),b.getBlockZ()));save();return true;}
 public Set<String> ids(){ConfigurationSection s=data.getConfigurationSection("properties");return s==null?Collections.emptySet():s.getKeys(false);}
 public String type(String id){return data.getString("properties."+id+".type","");} public double price(String id){return data.getDouble("properties."+id+".price");}
 public UUID owner(String id){String v=data.getString("properties."+id+".owner");try{return v==null?null:UUID.fromString(v);}catch(Exception e){return null;}}
 public boolean buy(String id,UUID buyer){if(!data.contains("properties."+id)||owner(id)!=null)return false;data.set("properties."+id+".owner",buyer.toString());save();return true;}
 public boolean inside(String id,Location l){ConfigurationSection s=data.getConfigurationSection("properties."+id);if(s==null||l.getWorld()==null||!l.getWorld().getName().equals(s.getString("world")))return false;int x=l.getBlockX(),y=l.getBlockY(),z=l.getBlockZ();return x>=s.getInt("minX")&&x<=s.getInt("maxX")&&y>=s.getInt("minY")&&y<=s.getInt("maxY")&&z>=s.getInt("minZ")&&z<=s.getInt("maxZ");}
 public String propertyAt(Location l){for(String id:ids())if(inside(id,l))return id;return null;}
 public boolean allowed(UUID player,Location l){String id=propertyAt(l);if(id==null)return true;UUID owner=owner(id);return owner!=null&&owner.equals(player);}
 private void save(){try{data.save(file);}catch(IOException e){plugin.getLogger().severe("Could not save properties.yml: "+e.getMessage());}}
}
