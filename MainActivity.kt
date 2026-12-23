package com.bonnetspjs.manager

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.text.NumberFormat
import java.util.Locale

private const val NAVY = 0xFF17365D.toInt()
private const val PALE = 0xFFF2F5F9.toInt()
private const val INK = 0xFF172536.toInt()

class Store(context: android.content.Context) : SQLiteOpenHelper(context, "bonnets_pjs.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE products(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,variant TEXT,opening INTEGER NOT NULL DEFAULT 0,cost REAL NOT NULL DEFAULT 0,price REAL NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE purchases(id INTEGER PRIMARY KEY AUTOINCREMENT,product_id INTEGER NOT NULL,qty INTEGER NOT NULL,unit_cost REAL NOT NULL,extra REAL NOT NULL DEFAULT 0,created TEXT DEFAULT CURRENT_TIMESTAMP)")
        db.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT,product_id INTEGER NOT NULL,qty INTEGER NOT NULL,unit_price REAL NOT NULL,unit_cost REAL NOT NULL,created TEXT DEFAULT CURRENT_TIMESTAMP)")
        db.execSQL("CREATE TABLE expenses(id INTEGER PRIMARY KEY AUTOINCREMENT,category TEXT NOT NULL,amount REAL NOT NULL,note TEXT,created TEXT DEFAULT CURRENT_TIMESTAMP)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun addProduct(name:String, variant:String, opening:Int, cost:Double, price:Double) {
        writableDatabase.insert("products", null, ContentValues().apply { put("name",name);put("variant",variant);put("opening",opening);put("cost",cost);put("price",price) })
    }
    fun products(): List<Product> {
        val out= mutableListOf<Product>(); readableDatabase.rawQuery("SELECT id,name,variant,opening,cost,price FROM products ORDER BY name",null).use { c -> while(c.moveToNext()) out.add(Product(c.getLong(0),c.getString(1),c.getString(2) ?: "",c.getInt(3),c.getDouble(4),c.getDouble(5))) }; return out
    }
    fun buy(id:Long,qty:Int,cost:Double,extra:Double) { writableDatabase.insert("purchases",null,ContentValues().apply { put("product_id",id);put("qty",qty);put("unit_cost",cost);put("extra",extra) }) }
    fun sell(id:Long,qty:Int,price:Double,cost:Double) { writableDatabase.insert("sales",null,ContentValues().apply { put("product_id",id);put("qty",qty);put("unit_price",price);put("unit_cost",cost) }) }
    fun expense(cat:String,amount:Double,note:String) { writableDatabase.insert("expenses",null,ContentValues().apply { put("category",cat);put("amount",amount);put("note",note) }) }
    fun stock(p:Product):Int { return p.opening + scalar("SELECT COALESCE(SUM(qty),0) FROM purchases WHERE product_id=?", arrayOf(p.id.toString())).toInt() - scalar("SELECT COALESCE(SUM(qty),0) FROM sales WHERE product_id=?", arrayOf(p.id.toString())).toInt() }
    fun salesTotal()=scalar("SELECT COALESCE(SUM(qty*unit_price),0) FROM sales")
    fun cogs()=scalar("SELECT COALESCE(SUM(qty*unit_cost),0) FROM sales")
    fun expensesTotal()=scalar("SELECT COALESCE(SUM(amount),0) FROM expenses")
    fun stockValue():Double { var total=0.0; products().forEach { total += stock(it)*it.cost }; return total }
    private fun scalar(sql:String,args:Array<String>?=null):Double { readableDatabase.rawQuery(sql,args).use { if(it.moveToFirst()) return it.getDouble(0) }; return 0.0 }
}
data class Product(val id:Long,val name:String,val variant:String,val opening:Int,val cost:Double,val price:Double)

class MainActivity : Activity() {
    private lateinit var store:Store
    private lateinit var body:LinearLayout
    private val money=NumberFormat.getNumberInstance(Locale.US)
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); store=Store(this); showHome() }
    private fun base(title:String):LinearLayout {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setBackgroundColor(PALE) }
        val header=TextView(this).apply { text=title;setTextColor(Color.WHITE);textSize=19f;setTypeface(null,1);setPadding(20,22,16,22);setBackgroundColor(NAVY) }
        root.addView(header,LinearLayout.LayoutParams(-1,-2)); body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(16,14,16,24) }
        val scroll=ScrollView(this);scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root);return root
    }
    private fun txt(s:String,size:Float=15f,bold:Boolean=false):TextView=TextView(this).apply { text=s;textSize=size;setTextColor(INK);if(bold)setTypeface(null,1);setPadding(2,7,2,7) }
    private fun button(s:String, action:()->Unit):Button=Button(this).apply { text=s;isAllCaps=false;setTextColor(Color.WHITE);backgroundTintList=android.content.res.ColorStateList.valueOf(NAVY);setOnClickListener{action()} }
    private fun card(label:String,value:String):LinearLayout { val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(14,10,14,12);setBackgroundColor(Color.WHITE) };box.addView(txt(label,13f));box.addView(txt(value,20f,true));return box }
    private fun ugx(v:Double)="UGX "+money.format(v)
    private fun showHome() {
        base("BONNETS & PJs BUSINESS MANAGER")
        body.addView(txt("BUSINESS OVERVIEW",13f,true))
        val grid=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        grid.addView(card("TOTAL SALES",ugx(store.salesTotal())))
        grid.addView(card("GROSS PROFIT",ugx(store.salesTotal()-store.cogs())))
        grid.addView(card("OPERATING EXPENSES",ugx(store.expensesTotal())))
        grid.addView(card("NET PROFIT",ugx(store.salesTotal()-store.cogs()-store.expensesTotal())))
        grid.addView(card("STOCK VALUE (at recorded unit cost)",ugx(store.stockValue())))
        body.addView(grid)
        body.addView(txt("MANAGE YOUR BUSINESS",13f,true))
        body.addView(button("＋  Add a product",::addProduct))
        body.addView(button("＋  Buy / restock",::purchase))
        body.addView(button("＋  Record a sale",::sale))
        body.addView(button("＋  Record an expense",::expense))
        body.addView(button("▦  View stock",::showStock))
        body.addView(button("↻  Refresh dashboard",::showHome))
        body.addView(txt("Your records are saved on this phone. Backup and restore will be added in the next build.",12f))
    }
    private fun field(hint:String):EditText=EditText(this).apply { this.hint=hint;singleLine=true }
    private fun form(title:String, fields:List<Pair<String,EditText>>, save:()->Unit) {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(20,8,20,8) }
        fields.forEach { (label,input)->box.addView(txt(label,13f,true));box.addView(input) }
        AlertDialog.Builder(this).setTitle(title).setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->save()}.show()
    }
    private fun addProduct() {
        val n=field("e.g. Satin bonnet");val v=field("Size / colour / type (optional)");val q=field("Opening quantity");val c=field("Buying cost per item (UGX)");val p=field("Selling price per item (UGX)")
        form("Add product",listOf("Product name" to n,"Variant" to v,"Opening stock" to q,"Unit buying cost" to c,"Unit selling price" to p)) {
            if(n.text.isBlank()||q.text.toString().toIntOrNull()==null||c.text.toString().toDoubleOrNull()==null||p.text.toString().toDoubleOrNull()==null){toast("Please enter a name and valid numbers");return@form}
            store.addProduct(n.text.toString().trim(),v.text.toString().trim(),q.text.toString().toInt(),c.text.toString().toDouble(),p.text.toString().toDouble());showHome()
        }
    }
    private fun chooseProduct(title:String, callback:(Product)->Unit) {
        val ps=store.products();if(ps.isEmpty()){toast("Add a product first");return};AlertDialog.Builder(this).setTitle(title).setItems(ps.map{"${it.name} ${it.variant} (stock: ${store.stock(it)})"}.toTypedArray()){_,which->callback(ps[which])}.show()
    }
    private fun purchase()=chooseProduct("Choose product to restock"){p->
        val q=field("Quantity purchased");val c=field("Buying cost per item (UGX)");val x=field("Transport / other buying cost (UGX)")
        form("Record stock purchase",listOf("Quantity" to q,"Unit buying cost" to c,"Extra costs" to x)){val qty=q.text.toString().toIntOrNull();val cost=c.text.toString().toDoubleOrNull();val extra=x.text.toString().ifBlank{"0"}.toDoubleOrNull();if(qty==null||qty<1||cost==null||extra==null){toast("Enter valid purchase details");return@form};store.buy(p.id,qty,cost,extra);showHome()}
    }
    private fun sale()=chooseProduct("Choose product sold"){p->
        val q=field("Quantity sold");val price=field("Selling price per item (UGX)").apply{setText(p.price.toString())}
        form("Record sale",listOf("Quantity" to q,"Selling price each" to price)){val qty=q.text.toString().toIntOrNull();val pr=price.text.toString().toDoubleOrNull();val available=store.stock(p);if(qty==null||qty<1||pr==null){toast("Enter valid sale details");return@form};if(qty>available){toast("Not enough stock. Available: $available");return@form};store.sell(p.id,qty,pr,p.cost);showHome()}
    }
    private fun expense() { val cat=field("e.g. Transport, packaging, delivery");val amount=field("Amount (UGX)");val note=field("Optional details");form("Record expense",listOf("Category" to cat,"Amount" to amount,"Details" to note)){val a=amount.text.toString().toDoubleOrNull();if(cat.text.isBlank()||a==null||a<0){toast("Enter a category and valid amount");return@form};store.expense(cat.text.toString(),a,note.text.toString());showHome()} }
    private fun showStock() { base("MY STOCK");val ps=store.products();if(ps.isEmpty())body.addView(txt("No products yet. Add your first product.")) else ps.forEach { p->body.addView(card("${p.name} — ${p.variant}","${store.stock(p)} items  •  Cost ${ugx(p.cost)}  •  Sell ${ugx(p.price)}")) };body.addView(button("Back to dashboard",::showHome)) }
    private fun toast(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
}
