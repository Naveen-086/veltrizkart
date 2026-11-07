import streamlit as st
import pandas as pd
import psycopg2
import plotly.express as px

# Configuration
st.set_page_config(page_title="Veltrizkart Analytics", layout="wide")

# Database connection
@st.cache_resource
def get_connection():
    try:
        conn = psycopg2.connect(
            dbname="veltrizkart",
            user="veltrizkart",
            password="veltrizkart_local_password",
            host="localhost",
            port="5432"
        )
        return conn
    except Exception as e:
        st.error(f"Error connecting to DB: {e}")
        return None

conn = get_connection()

if not conn:
    st.stop()

st.title("Veltrizkart Admin Analytics Dashboard")

# Load data
@st.cache_data(ttl=60)
def load_data():
    users_df = pd.read_sql("SELECT u.id, u.created_at, r.name as role FROM users u JOIN user_roles ur ON u.id = ur.user_id JOIN roles r ON ur.role_id = r.id", conn)
    products_df = pd.read_sql("SELECT id, status, price, created_at FROM products", conn)
    orders_df = pd.read_sql("SELECT id, status, total_amount, created_at FROM orders", conn)
    return users_df, products_df, orders_df

users_df, products_df, orders_df = load_data()

# Metrics
col1, col2, col3, col4 = st.columns(4)
col1.metric("Total Users", len(users_df))
col2.metric("Total Products", len(products_df))
col3.metric("Total Orders", len(orders_df))
total_revenue = orders_df['total_amount'].sum() if not orders_df.empty else 0
col4.metric("Total Revenue", f"₹{total_revenue:,.2f}")

st.divider()

# Charts
col_a, col_b = st.columns(2)

with col_a:
    st.subheader("Users by Role")
    if not users_df.empty:
        role_counts = users_df['role'].value_counts().reset_index()
        role_counts.columns = ['Role', 'Count']
        fig1 = px.pie(role_counts, values='Count', names='Role', hole=0.4, color_discrete_sequence=px.colors.qualitative.Pastel)
        st.plotly_chart(fig1, use_container_width=True)
    else:
        st.info("No user data available.")

with col_b:
    st.subheader("Orders Over Time")
    if not orders_df.empty:
        orders_df['date'] = pd.to_datetime(orders_df['created_at']).dt.date
        daily_orders = orders_df.groupby('date').size().reset_index(name='Order Count')
        fig2 = px.line(daily_orders, x='date', y='Order Count', markers=True, line_shape='spline')
        fig2.update_layout(xaxis_title="Date", yaxis_title="Number of Orders")
        st.plotly_chart(fig2, use_container_width=True)
    else:
        st.info("No order data available.")

st.divider()

st.subheader("Product Status Breakdown")
if not products_df.empty:
    status_counts = products_df['status'].value_counts().reset_index()
    status_counts.columns = ['Status', 'Count']
    fig3 = px.bar(status_counts, x='Status', y='Count', color='Status', color_discrete_sequence=px.colors.qualitative.Set2)
    st.plotly_chart(fig3, use_container_width=True)
else:
    st.info("No product data available.")

st.caption("Data is cached for 60 seconds. Reload page to fetch latest data.")
